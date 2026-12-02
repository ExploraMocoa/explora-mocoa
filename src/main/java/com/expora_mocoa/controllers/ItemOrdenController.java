package com.expora_mocoa.controllers;

import com.expora_mocoa.entities.ItemOrden;
import com.expora_mocoa.services.ItemOrdenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/items-orden")
@CrossOrigin(origins = "*")
public class ItemOrdenController {

    private final ItemOrdenService service;

    public ItemOrdenController(ItemOrdenService service) {
        this.service = service;
    }

    @GetMapping
    public List<ItemOrden> listar(@RequestParam(required = false) Long ordenId, Authentication authentication) {
        if (ordenId != null) {
            return service.findByOrden(ordenId, authentication);
        }
        return service.findAll(authentication);
    }

    @GetMapping("/{id}")
    public ItemOrden obtener(@PathVariable Long id, Authentication authentication) {
        return service.findById(id, authentication);
    }

    @PostMapping
    public ResponseEntity<ItemOrden> crear(@Valid @RequestBody ItemOrden item, Authentication authentication) {
        return new ResponseEntity<>(service.create(item, authentication), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ItemOrden actualizar(@PathVariable Long id, @RequestBody ItemOrden item,
            Authentication authentication) {
        return service.update(id, item, authentication);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, Authentication authentication) {
        service.delete(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
