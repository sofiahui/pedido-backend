package cl.duocuc.pedidos360.bff.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Los orígenes permitidos vienen de CORS_ALLOWED_ORIGINS: en la nube el frontend no está en localhost. */
@SpringBootTest(properties = {
        "CORS_ALLOWED_ORIGINS=https://pedidos.example.test,http://localhost:4200",
        "downstream.catalog.base-url=http://localhost:1"   // nadie escucha: solo importa la autorización
})
@AutoConfigureMockMvc
class CorsAndRolesTest {

    @Autowired
    private MockMvc mvc;

    /** Se reemplaza la validación de la firma; la conversión de roles es la real. */
    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void elOrigenDeLaNubeEstaPermitido() throws Exception {
        mvc.perform(options("/api/orders")
                        .header(HttpHeaders.ORIGIN, "https://pedidos.example.test")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://pedidos.example.test"));
    }

    @Test
    void otroOrigenSeRechaza() throws Exception {
        mvc.perform(options("/api/orders")
                        .header(HttpHeaders.ORIGIN, "https://otro.example.test")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unClientePasaElFiltroDeRolAlLeerElCatalogo() throws Exception {
        when(jwtDecoder.decode("prueba")).thenReturn(Jwt.withTokenValue("prueba")
                .header("alg", "none")
                .claim("roles", List.of("Cliente"))
                .build());

        int status = mvc.perform(get("/api/catalog/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer prueba"))
                .andReturn().getResponse().getStatus();

        assertThat(status).isNotIn(401, 403);
    }
}
