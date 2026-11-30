package cl.duoc.pixelvault.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Usuario autenticado de la petición actual (se obtiene con @AuthenticationPrincipal o con AuthUser.actual()). */
public record AuthUser(Long id, String correo, String rol, String nombreCompleto) {

    public boolean esAdmin() {
        return "Administrador".equals(rol);
    }

    /** Usuario de la petición en curso, o null si es un visitante sin token. */
    public static AuthUser actual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof AuthUser usuario ? usuario : null;
    }
}
