package com.expora_mocoa.controllers;

import com.expora_mocoa.entities.Orden;
import com.expora_mocoa.services.OrdenService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ordenes")
@CrossOrigin(origins = "*")
public class OrdenController {

    private final OrdenService service;

    public OrdenController(OrdenService service) {
        this.service = service;
    }

    @GetMapping
    public List<Orden> listar(@RequestParam(required = false) Long usuarioId, Authentication authentication) {
        return service.findAll(authentication, usuarioId);
    }

    @GetMapping("/{id}")
    public Orden obtener(@PathVariable Long id, Authentication authentication) {
        return service.findById(id, authentication);
    }

    @PostMapping
    public ResponseEntity<Orden> crear(@Valid @RequestBody Orden orden, Authentication authentication) {
        return new ResponseEntity<>(service.create(orden, authentication), HttpStatus.CREATED);
    }

    @PatchMapping("/{id}/estado")
    public Orden cambiarEstado(@PathVariable Long id, @RequestBody Map<String, String> body,
            Authentication authentication) {
        return service.cambiarEstado(id, body.get("estado"), authentication);
    }

    @PostMapping("/{id}/recalcular")
    public Orden recalcular(@PathVariable Long id, Authentication authentication) {
        return service.recalcularTotal(id, authentication);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, Authentication authentication) {
        service.delete(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
