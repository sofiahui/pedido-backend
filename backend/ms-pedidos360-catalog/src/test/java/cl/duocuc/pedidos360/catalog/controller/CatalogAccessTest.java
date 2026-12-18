package cl.duocuc.pedidos360.catalog.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Un Cliente crea pedidos, y orders consulta el catálogo con el token de ese mismo Cliente:
 * necesita leer productos, pero no puede modificarlos.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CatalogAccessTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void unClientePuedeLeerElCatalogo() throws Exception {
        mvc.perform(get("/api/catalog/products").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"))))
                .andExpect(status().isOk());
    }

    @Test
    void unClienteNoPuedeModificarElCatalogo() throws Exception {
        var cliente = jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"));

        mvc.perform(delete("/api/catalog/products/1").with(cliente)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/catalog/products/1/stock").with(cliente)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"delta\":-1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinTokenNoSeLee() throws Exception {
        mvc.perform(get("/api/catalog/products")).andExpect(status().isUnauthorized());
    }
}
