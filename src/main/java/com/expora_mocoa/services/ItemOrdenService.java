package com.expora_mocoa.services;

import com.expora_mocoa.entities.Comida;
import com.expora_mocoa.entities.ItemOrden;
import com.expora_mocoa.entities.Orden;
import com.expora_mocoa.repositories.ComidaRepository;
import com.expora_mocoa.repositories.ItemOrdenRepository;
import com.expora_mocoa.repositories.OrdenRepository;
import com.expora_mocoa.security.ResourceAuthorizationService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class ItemOrdenService {

    private final ItemOrdenRepository repository;
    private final OrdenRepository ordenRepository;
    private final ComidaRepository comidaRepository;
    private final OrdenService ordenService;
    private final ResourceAuthorizationService authorizationService;

    public ItemOrdenService(
            ItemOrdenRepository repository,
            OrdenRepository ordenRepository,
            ComidaRepository comidaRepository,
            OrdenService ordenService,
            ResourceAuthorizationService authorizationService) {

        this.repository = repository;
        this.ordenRepository = ordenRepository;
        this.comidaRepository = comidaRepository;
        this.ordenService = ordenService;
        this.authorizationService = authorizationService;
    }

    @Transactional(readOnly = true)
    public List<ItemOrden> findAll(Authentication authentication) {
        if (authorizationService.isAdmin(authentication)) {
            return repository.findAll();
        }

        Long userId = authorizationService.currentUser(authentication).getId();
        return repository.findByOrden_Usuario_Id(userId);
    }

    @Transactional(readOnly = true)
    public ItemOrden findById(Long id, Authentication authentication) {
        ItemOrden item = repository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Item no encontrado con id " + id));

        authorizationService.requireOwnerOrAdmin(
                item.getOrden().getUsuario(), authentication);

        return item;
    }

    @Transactional(readOnly = true)
    public List<ItemOrden> findByOrden(
            Long ordenId, Authentication authentication) {

        ordenService.findById(ordenId, authentication);
        return repository.findByOrdenId(ordenId);
    }

    public ItemOrden create(
            ItemOrden item, Authentication authentication) {

        if (item.getOrden() == null || item.getOrden().getId() == null) {
            throw new IllegalArgumentException("La orden es obligatoria");
        }

        if (item.getComida() == null || item.getComida().getId() == null) {
            throw new IllegalArgumentException("La comida es obligatoria");
        }

        Orden orden = ordenRepository.findById(item.getOrden().getId())
                .orElseThrow(() ->
                        new EntityNotFoundException("Orden no encontrada"));

        authorizationService.requireOwnerOrAdmin(
                orden.getUsuario(), authentication);

        Comida comida = comidaRepository.findById(item.getComida().getId())
                .orElseThrow(() ->
                        new EntityNotFoundException("Comida no encontrada"));

        if (item.getCantidad() == null || item.getCantidad() < 1) {
            item.setCantidad(1);
        }

        // El precio siempre se obtiene de la comida guardada.
        item.setPrecioUnitario(precioDeLaComida(comida));
        item.setOrden(orden);
        item.setComida(comida);

        ItemOrden guardado = repository.save(item);
        ordenService.recalcularTotal(orden.getId(), authentication);

        return guardado;
    }

    public ItemOrden update(
            Long id, ItemOrden datos, Authentication authentication) {

        ItemOrden item = findById(id, authentication);

        if (datos.getCantidad() != null) {
            if (datos.getCantidad() < 1) {
                throw new IllegalArgumentException("La cantidad mínima es 1");
            }

            item.setCantidad(datos.getCantidad());
        }

        // Al cambiar solo la cantidad, conserva el precio de compra.
        // Al cambiar la comida, usa el precio guardado de la nueva comida.
        if (datos.getComida() != null
                && datos.getComida().getId() != null
                && !datos.getComida().getId().equals(item.getComida().getId())) {

            Comida comida = comidaRepository.findById(datos.getComida().getId())
                    .orElseThrow(() ->
                            new EntityNotFoundException("Comida no encontrada"));

            item.setPrecioUnitario(precioDeLaComida(comida));
            item.setComida(comida);
        }

        ItemOrden guardado = repository.save(item);
        ordenService.recalcularTotal(
                item.getOrden().getId(), authentication);

        return guardado;
    }

    public void delete(Long id, Authentication authentication) {
        ItemOrden item = findById(id, authentication);
        Long ordenId = item.getOrden().getId();

        repository.delete(item);
        ordenService.recalcularTotal(ordenId, authentication);
    }

    private BigDecimal precioDeLaComida(Comida comida) {
        BigDecimal precio = comida.getPrecio();

        if (precio == null || precio.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "La comida debe tener un precio válido");
        }

        return precio;
    }
}
