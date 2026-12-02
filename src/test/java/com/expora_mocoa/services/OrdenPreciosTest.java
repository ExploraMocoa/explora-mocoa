package com.expora_mocoa.services;

import com.expora_mocoa.entities.Comida;
import com.expora_mocoa.entities.ItemOrden;
import com.expora_mocoa.entities.Orden;
import com.expora_mocoa.entities.Usuario;
import com.expora_mocoa.repositories.ComidaRepository;
import com.expora_mocoa.repositories.ItemOrdenRepository;
import com.expora_mocoa.repositories.OrdenRepository;
import com.expora_mocoa.security.ResourceAuthorizationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrdenPreciosTest {

    @Mock ItemOrdenRepository itemRepository;
    @Mock OrdenRepository ordenRepository;
    @Mock ComidaRepository comidaRepository;
    @Mock OrdenService ordenService;
    @Mock ResourceAuthorizationService authorizationService;
    @Mock Authentication authentication;

    @InjectMocks
    ItemOrdenService itemService;

    private Comida comida(Long id, String precio) {
        Comida comida = new Comida();
        comida.setId(id);
        comida.setPrecio(new BigDecimal(precio));
        return comida;
    }

    private ItemOrden item() {
        Orden orden = new Orden();
        orden.setId(1L);

        ItemOrden item = new ItemOrden();
        item.setId(10L);
        item.setOrden(orden);
        item.setComida(comida(5L, "12000"));
        item.setCantidad(2);
        item.setPrecioUnitario(new BigDecimal("12000"));

        return item;
    }

    private void prepararActualizacion(ItemOrden item) {
        when(itemRepository.findById(10L))
                .thenReturn(Optional.of(item));

        when(itemRepository.save(any(ItemOrden.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void crearIgnoraElPrecioEnviadoPorElCliente() {
        ItemOrden entrada = item();
        entrada.setId(null);
        entrada.setPrecioUnitario(BigDecimal.ONE);

        when(ordenRepository.findById(1L))
                .thenReturn(Optional.of(entrada.getOrden()));

        when(comidaRepository.findById(5L))
                .thenReturn(Optional.of(comida(5L, "12000")));

        when(itemRepository.save(any(ItemOrden.class)))
                .thenAnswer(i -> i.getArgument(0));

        ItemOrden resultado = itemService.create(entrada, authentication);

        assertEquals(
                new BigDecimal("12000"), resultado.getPrecioUnitario());

        verify(ordenService).recalcularTotal(1L, authentication);
    }

    @Test
    void actualizarCantidadConservaElPrecioDeCompra() {
        ItemOrden existente = item();

        // El catálogo cambió, pero el ítem conserva su precio de compra.
        existente.getComida().setPrecio(new BigDecimal("15000"));
        prepararActualizacion(existente);

        ItemOrden datos = new ItemOrden();
        datos.setCantidad(3);
        datos.setPrecioUnitario(BigDecimal.ONE);

        ItemOrden resultado =
                itemService.update(10L, datos, authentication);

        assertEquals(3, resultado.getCantidad());
        assertEquals(
                new BigDecimal("12000"), resultado.getPrecioUnitario());

        verify(ordenService).recalcularTotal(1L, authentication);
    }

    @Test
    void cambiarComidaUsaElPrecioGuardadoDeLaNuevaComida() {
        prepararActualizacion(item());

        when(comidaRepository.findById(6L))
                .thenReturn(Optional.of(comida(6L, "18000")));

        ItemOrden datos = new ItemOrden();
        datos.setCantidad(2);
        datos.setComida(comida(6L, "1"));
        datos.setPrecioUnitario(BigDecimal.ONE);

        ItemOrden resultado =
                itemService.update(10L, datos, authentication);

        assertEquals(6L, resultado.getComida().getId());
        assertEquals(
                new BigDecimal("18000"), resultado.getPrecioUnitario());

        verify(ordenService).recalcularTotal(1L, authentication);
    }

    @Test
    void reenviarLaMismaComidaConservaElPrecioDeCompra() {
        ItemOrden existente = item();
        existente.getComida().setPrecio(new BigDecimal("15000"));
        prepararActualizacion(existente);

        ItemOrden datos = new ItemOrden();
        datos.setCantidad(2);
        datos.setComida(comida(5L, "1"));
        datos.setPrecioUnitario(BigDecimal.ONE);

        ItemOrden resultado =
                itemService.update(10L, datos, authentication);

        assertEquals(
                new BigDecimal("12000"), resultado.getPrecioUnitario());

        verifyNoInteractions(comidaRepository);
    }

    @Test
    void crearOrdenIgnoraElTotalEnviadoPorElCliente() {
        OrdenService servicio =
                new OrdenService(ordenRepository, authorizationService);

        Usuario usuario = new Usuario();
        Orden orden = new Orden();
        orden.setUsuario(usuario);
        orden.setTotal(new BigDecimal("99999"));

        when(authorizationService.resolveUser(authentication, usuario))
                .thenReturn(usuario);

        when(ordenRepository.save(any(Orden.class)))
                .thenAnswer(i -> i.getArgument(0));

        Orden resultado = servicio.create(orden, authentication);

        assertEquals(
                0, BigDecimal.ZERO.compareTo(resultado.getTotal()));

        assertTrue(resultado.getItems().isEmpty());
    }

    @Test
    void recalcularSumaCantidadPorPrecioDeTodosLosItems() {
        OrdenService servicio =
                new OrdenService(ordenRepository, authorizationService);

        Orden orden = new Orden();

        ItemOrden primero = item();
        ItemOrden segundo = item();
        segundo.setCantidad(3);
        segundo.setPrecioUnitario(new BigDecimal("8000.50"));

        orden.setItems(List.of(primero, segundo));

        when(ordenRepository.findById(1L))
                .thenReturn(Optional.of(orden));

        when(ordenRepository.save(orden)).thenReturn(orden);

        Orden resultado = servicio.recalcularTotal(1L, authentication);

        // 2 × 12000 + 3 × 8000.50 = 48001.50
        assertEquals(
                0, new BigDecimal("48001.50").compareTo(resultado.getTotal()));
    }

    @Test
    void estadoInvalidoNoSeGuarda() {
        OrdenService servicio =
                new OrdenService(ordenRepository, authorizationService);

        Orden orden = new Orden();

        when(ordenRepository.findById(1L))
                .thenReturn(Optional.of(orden));

        assertThrows(
                IllegalArgumentException.class,
                () -> servicio.cambiarEstado(
                        1L, "INVENTADO", authentication));

        assertEquals("PENDIENTE", orden.getEstado());

        verify(ordenRepository, never()).save(any(Orden.class));
    }
}
