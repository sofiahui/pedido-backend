package cl.duocuc.pedidos360.bff.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.net.URI;

/**
 * Enruta hacia los servicios de streaming: reportería y auditoría (solo lectura) y el
 * administrador de Kafka. Cada uno vuelve a validar el token y el rol por su cuenta.
 */
@RestController
public class StreamingProxyController {

    private final RestClient restClient;
    private final String reportUrl;
    private final String auditUrl;
    private final String kafkaAdminUrl;

    public StreamingProxyController(
            @Value("${downstream.report.base-url}") String reportUrl,
            @Value("${downstream.audit.base-url}") String auditUrl,
            @Value("${downstream.kafkaadmin.base-url}") String kafkaAdminUrl) {
        this.restClient = RestClient.create();
        this.reportUrl = reportUrl;
        this.auditUrl = auditUrl;
        this.kafkaAdminUrl = kafkaAdminUrl;
    }

    @GetMapping("/api/report/**")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> report(HttpServletRequest request,
                                         @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return forward(reportUrl, request, null, authorization);
    }

    @GetMapping("/api/audit/**")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public ResponseEntity<String> audit(HttpServletRequest request,
                                        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return forward(auditUrl, request, null, authorization);
    }

    @RequestMapping("/api/kafka/**")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> kafka(HttpServletRequest request,
                                        @RequestBody(required = false) String body,
                                        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return forward(kafkaAdminUrl, request, body, authorization);
    }

    private ResponseEntity<String> forward(String baseUrl, HttpServletRequest request, String body,
                                           String authorization) {
        String query = request.getQueryString();
        URI target = URI.create(baseUrl + request.getRequestURI() + (query == null ? "" : "?" + query));
        RestClient.RequestBodySpec spec = restClient.method(HttpMethod.valueOf(request.getMethod())).uri(target);
        if (body != null) {
            ProxySupport.json(spec).body(body);
        }
        return ProxySupport.forward(spec, authorization);
    }
}
