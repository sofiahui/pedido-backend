package cl.duocuc.pedidos360.orders.messaging.kafka;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

/** Obtiene quién hizo la acción (usuario y roles del JWT) y desde dónde (IP de origen). */
@Component
public class ActorContext {

    public record Actor(String name, List<String> roles, String source) {
    }

    public Actor current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String name = authentication == null ? "sistema" : readableName(authentication);
        List<String> roles = authentication == null
                ? List.of()
                : authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        return new Actor(name, roles, source());
    }

    /** El identificador interno de Azure no dice nada en la auditoría: se prefiere el correo, luego el nombre. */
    private String readableName(Authentication authentication) {
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            for (String claim : List.of("preferred_username", "name")) {
                String value = jwt.getClaimAsString(claim);
                if (value != null && !value.isBlank()) {
                    return value;
                }
            }
        }
        return authentication.getName();
    }

    private String source() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            return forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
        }
        return "interno";
    }
}
