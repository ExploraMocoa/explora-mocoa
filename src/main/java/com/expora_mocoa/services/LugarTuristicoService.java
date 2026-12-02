package com.expora_mocoa.services;

import com.expora_mocoa.dto.ClimaResponse;
import com.expora_mocoa.entities.Categoria;
import com.expora_mocoa.entities.LugarTuristico;
import com.expora_mocoa.repositories.CategoriaRepository;
import com.expora_mocoa.repositories.LugarTuristicoRepository;
import com.expora_mocoa.security.ResourceAuthorizationService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class LugarTuristicoService {

    private final LugarTuristicoRepository repository;
    private final CategoriaRepository categoriaRepository;
    private final ResourceAuthorizationService authorizationService;
    private final ClimaService climaService;

    public LugarTuristicoService(LugarTuristicoRepository repository,
            CategoriaRepository categoriaRepository,
            ResourceAuthorizationService authorizationService,
            ClimaService climaService) {
        this.repository = repository;
        this.categoriaRepository = categoriaRepository;
        this.authorizationService = authorizationService;
        this.climaService = climaService;
    }

    @Transactional(readOnly = true)
    public List<LugarTuristico> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public LugarTuristico findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Lugar turístico no encontrado con id " + id));
    }

    @Transactional(readOnly = true)
    public List<LugarTuristico> findByCategoria(Long categoriaId) {
        return repository.findByCategoriaId(categoriaId);
    }

    @Transactional(readOnly = true)
    public List<LugarTuristico> findByUsuario(Long usuarioId) {
        return repository.findByUsuarioId(usuarioId);
    }

    @Transactional(readOnly = true)
    public ClimaResponse obtenerClima(Long id) {
        LugarTuristico lugar = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Lugar turístico no encontrado con id " + id));
        return climaService.obtenerClimaPorLugar(lugar);
    }

    public LugarTuristico create(LugarTuristico lugar, Authentication authentication) {
        ClimaService.validarCoordenadas(lugar.getLatitud(), lugar.getLongitud());
        if (lugar.getNombre() == null || lugar.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del lugar es obligatorio");
        }
        if (lugar.getCategoria() == null || lugar.getCategoria().getId() == null) {
            throw new IllegalArgumentException("La categoría es obligatoria");
        }
        Categoria categoria = categoriaRepository.findById(lugar.getCategoria().getId())
                .orElseThrow(() -> new EntityNotFoundException("Categoría no encontrada"));
        lugar.setCategoria(categoria);
        lugar.setUsuario(authorizationService.resolveUser(authentication, lugar.getUsuario()));
        return repository.save(lugar);
    }

    public LugarTuristico update(Long id, LugarTuristico datos, Authentication authentication) {
        LugarTuristico lugar = findById(id);
        authorizationService.requireOwnerUpdate(lugar.getUsuario(), datos.getUsuario(), authentication);
        ClimaService.validarCoordenadas(datos.getLatitud(), datos.getLongitud());
        if (datos.getNombre() != null && !datos.getNombre().isBlank()) {
            lugar.setNombre(datos.getNombre().trim());
        }
        if (datos.getDescripcion() != null) {
            lugar.setDescripcion(datos.getDescripcion());
        }
        if (datos.getUbicacion() != null) {
            lugar.setUbicacion(datos.getUbicacion());
        }
        if (datos.getLatitud() != null) {
            lugar.setLatitud(datos.getLatitud());
        }
        if (datos.getLongitud() != null) {
            lugar.setLongitud(datos.getLongitud());
        }
        if (datos.getImagenUrl() != null) {
            lugar.setImagenUrl(datos.getImagenUrl());
        }
        if (datos.getCategoria() != null && datos.getCategoria().getId() != null) {
            Categoria categoria = categoriaRepository.findById(datos.getCategoria().getId())
                    .orElseThrow(() -> new EntityNotFoundException("Categoría no encontrada"));
            lugar.setCategoria(categoria);
        }
        if (datos.getUsuario() != null && datos.getUsuario().getId() != null) {
            if (authorizationService.isAdmin(authentication)) {
                lugar.setUsuario(authorizationService.resolveUser(authentication, datos.getUsuario()));
            }
        }
        return repository.save(lugar);
    }

    public void delete(Long id, Authentication authentication) {
        LugarTuristico lugar = findById(id);
        authorizationService.requireOwnerOrAdmin(lugar.getUsuario(), authentication);
        // CASCADE: se borran servicios y reseñas. Eventos quedan con lugar NULL (SET NULL).
        repository.delete(lugar);
    }
}
