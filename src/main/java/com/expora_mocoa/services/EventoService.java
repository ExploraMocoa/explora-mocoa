package com.expora_mocoa.services;

import com.expora_mocoa.entities.Evento;
import com.expora_mocoa.entities.LugarTuristico;
import com.expora_mocoa.repositories.EventoRepository;
import com.expora_mocoa.repositories.LugarTuristicoRepository;
import com.expora_mocoa.security.ResourceAuthorizationService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class EventoService {

    private final EventoRepository repository;
    private final LugarTuristicoRepository lugarRepository;
    private final ResourceAuthorizationService authorizationService;

    public EventoService(EventoRepository repository,
            LugarTuristicoRepository lugarRepository,
            ResourceAuthorizationService authorizationService) {
        this.repository = repository;
        this.lugarRepository = lugarRepository;
        this.authorizationService = authorizationService;
    }

    @Transactional(readOnly = true)
    public List<Evento> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Evento findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Evento no encontrado con id " + id));
    }

    public Evento create(Evento evento, Authentication authentication) {
        if (evento.getNombre() == null || evento.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del evento es obligatorio");
        }
        evento.setUsuario(authorizationService.resolveUser(authentication, evento.getUsuario()));
        // El lugar es opcional (ON DELETE SET NULL)
        if (evento.getLugarTuristico() != null && evento.getLugarTuristico().getId() != null) {
            LugarTuristico lugar = lugarRepository.findById(evento.getLugarTuristico().getId())
                    .orElseThrow(() -> new EntityNotFoundException("Lugar turístico no encontrado"));
            evento.setLugarTuristico(lugar);
        } else {
            evento.setLugarTuristico(null);
        }
        return repository.save(evento);
    }

    public Evento update(Long id, Evento datos, Authentication authentication) {
        Evento evento = findById(id);
        authorizationService.requireOwnerUpdate(evento.getUsuario(), datos.getUsuario(), authentication);
        if (datos.getNombre() != null && !datos.getNombre().isBlank()) {
            evento.setNombre(datos.getNombre().trim());
        }
        if (datos.getDescripcion() != null) {
            evento.setDescripcion(datos.getDescripcion());
        }
        if (datos.getFecha() != null) {
            evento.setFecha(datos.getFecha());
        }
        if (datos.getCategoria() != null) {
            evento.setCategoria(datos.getCategoria());
        }
        if (datos.getLugarTuristico() != null) {
            if (datos.getLugarTuristico().getId() == null) {
                evento.setLugarTuristico(null);
            } else {
                LugarTuristico lugar = lugarRepository.findById(datos.getLugarTuristico().getId())
                        .orElseThrow(() -> new EntityNotFoundException("Lugar turístico no encontrado"));
                evento.setLugarTuristico(lugar);
            }
        }
        if (datos.getUsuario() != null && datos.getUsuario().getId() != null) {
            if (authorizationService.isAdmin(authentication)) {
                evento.setUsuario(authorizationService.resolveUser(authentication, datos.getUsuario()));
            }
        }
        return repository.save(evento);
    }

    public void delete(Long id, Authentication authentication) {
        Evento evento = findById(id);
        authorizationService.requireOwnerOrAdmin(evento.getUsuario(), authentication);
        repository.delete(evento);
    }
}
