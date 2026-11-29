package cl.duocuc.pedidos360.kafkaadmin.controller;

import cl.duocuc.pedidos360.kafkaadmin.exception.ResourceConflictException;
import cl.duocuc.pedidos360.kafkaadmin.service.KafkaAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class KafkaAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private KafkaAdminService service;

    private static RequestPostProcessor conRol(String role) {
        return jwt().authorities(List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test
    void sinTokenEs401YSinRolAdminEs403() throws Exception {
        mockMvc.perform(get("/api/kafka/topics")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/kafka/topics").with(conRol("OPERADOR"))).andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void validaLosDatosDeUnTopicoNuevo() throws Exception {
        for (String body : List.of(
                "{\"name\":\"con espacios\",\"partitions\":3,\"replicationFactor\":3}",
                "{\"name\":\"t\",\"partitions\":0,\"replicationFactor\":3}",
                "{\"name\":\"t\",\"partitions\":3}",
                "{\"name\":\"t\",\"partitions\":3,\"replicationFactor\":3,\"cleanupPolicy\":\"borrar\"}")) {
            mockMvc.perform(post("/api/kafka/topics").with(conRol("ADMIN"))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }

    @Test
    void unTopicoProtegidoResponde409() throws Exception {
        doThrow(new ResourceConflictException("del sistema")).when(service).deleteTopic("orders.events");

        mockMvc.perform(delete("/api/kafka/topics/orders.events").with(conRol("ADMIN")))
                .andExpect(status().isConflict());
    }
}
