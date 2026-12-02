package com.expora_mocoa.services;
 
import com.expora_mocoa.entities.Categoria;
import com.expora_mocoa.entities.LugarTuristico;
import com.expora_mocoa.entities.Usuario;
import com.expora_mocoa.repositories.CategoriaRepository;
import com.expora_mocoa.repositories.LugarTuristicoRepository;
import com.expora_mocoa.security.ResourceAuthorizationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
 
import java.util.Optional;
 
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
 
// Prueba unitaria de LugarTuristicoService (capa Service). Autora: Valery
@ExtendWith(MockitoExtension.class)
class LugarTuristicoServiceTest {
 
    @Mock
    private LugarTuristicoRepository lugarRepository;
 
    @Mock
    private CategoriaRepository categoriaRepository;
 
    @Mock
    private ResourceAuthorizationService authorizationService;
 
    @Mock
    private ClimaService climaService;

    @InjectMocks
    private LugarTuristicoService lugarService;
 
    // Prueba 2: crea el lugar cuando la categoría y el usuario existen
    @Test
    void crear_conCategoriaYUsuario_guardaElLugar() {
        Categoria categoria = new Categoria("Naturaleza", "Ríos");
        categoria.setId(1L);
        Usuario propietario = new Usuario();
        propietario.setId(2L);
 
        LugarTuristico lugar = new LugarTuristico();
        lugar.setNombre("Fin del Mundo");
        lugar.setCategoria(categoria);
        lugar.setUsuario(propietario);
        lugar.setLatitud(4.55);
        lugar.setLongitud(-75.88);
 
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(categoria));
        Authentication authentication = mock(Authentication.class);
        when(authorizationService.resolveUser(authentication, propietario)).thenReturn(propietario);
        when(lugarRepository.save(any(LugarTuristico.class))).thenAnswer(inv -> inv.getArgument(0));
 
        LugarTuristico guardado = lugarService.create(lugar, authentication);
 
        assertEquals("Fin del Mundo", guardado.getNombre());
        assertEquals("Naturaleza", guardado.getCategoria().getNombre());
        assertEquals(4.55, guardado.getLatitud());
        assertEquals(-75.88, guardado.getLongitud());
        verify(lugarRepository).save(lugar);
    }
}
