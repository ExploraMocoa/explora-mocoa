package com.expora_mocoa.security;

import com.expora_mocoa.entities.Usuario;
import com.expora_mocoa.repositories.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class ResourceAuthorizationService {

    private final UsuarioRepository usuarioRepository;

    public ResourceAuthorizationService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario currentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new AccessDeniedException("Se requiere un usuario autenticado");
        }
        return usuarioRepository.findByCorreo(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("El usuario autenticado ya no existe"));
    }

    public boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }

    public Usuario resolveUser(Authentication authentication, Usuario requestedUser) {
        if (isAdmin(authentication) && requestedUser != null && requestedUser.getId() != null) {
            return usuarioRepository.findById(requestedUser.getId())
                    .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));
        }
        return currentUser(authentication);
    }

    public void requireOwnerOrAdmin(Usuario owner, Authentication authentication) {
        if (isAdmin(authentication)) {
            return;
        }
        Usuario currentUser = currentUser(authentication);
        if (owner == null || !Objects.equals(owner.getId(), currentUser.getId())) {
            throw new AccessDeniedException("Acceso denegado: no eres propietario del recurso");
        }
    }

    public void requireOwnerUpdate(Usuario owner, Usuario requestedOwner, Authentication authentication) {
        requireOwnerOrAdmin(owner, authentication);
        if (!isAdmin(authentication) && requestedOwner != null && requestedOwner.getId() != null
                && (owner == null || !Objects.equals(owner.getId(), requestedOwner.getId()))) {
            throw new AccessDeniedException("No puedes reasignar un recurso a otro usuario");
        }
    }
}
