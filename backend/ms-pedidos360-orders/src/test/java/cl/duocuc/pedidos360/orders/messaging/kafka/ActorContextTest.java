package cl.duocuc.pedidos360.orders.messaging.kafka;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** En la auditoría tiene que verse quién fue, no el identificador interno que Azure le asigna. */
class ActorContextTest {

    private final ActorContext actorContext = new ActorContext();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private void login(Jwt.Builder token) {
        Jwt jwt = token.header("alg", "none").subject("e2mzM6gWwKImqScG0r3frvu5Mu9dc").build();
        SecurityContextHolder.getContext().setAuthentication(
                new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    }

    @Test
    void usaElCorreoDelUsuarioCuandoElTokenLoTrae() {
        login(Jwt.withTokenValue("t").claim("preferred_username", "sofia@duoc.test").claim("name", "Sofía"));

        assertThat(actorContext.current().name()).isEqualTo("sofia@duoc.test");
        assertThat(actorContext.current().roles()).containsExactly("ROLE_ADMIN");
    }

    @Test
    void sinCorreoUsaElNombre() {
        login(Jwt.withTokenValue("t").claim("name", "Sofía"));

        assertThat(actorContext.current().name()).isEqualTo("Sofía");
    }

    @Test
    void sinNombreNiCorreoUsaElIdentificador() {
        login(Jwt.withTokenValue("t").claim("scp", "access_as_user"));

        assertThat(actorContext.current().name()).isEqualTo("e2mzM6gWwKImqScG0r3frvu5Mu9dc");
    }

    @Test
    void sinSesionEsElSistema() {
        assertThat(actorContext.current().name()).isEqualTo("sistema");
    }
}
