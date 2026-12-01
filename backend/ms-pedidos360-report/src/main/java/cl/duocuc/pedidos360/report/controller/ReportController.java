package cl.duocuc.pedidos360.report.controller;

import cl.duocuc.pedidos360.report.dto.KpiReport;
import cl.duocuc.pedidos360.report.service.KpiService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/report")
public class ReportController {

    private final KpiService kpiService;

    public ReportController(KpiService kpiService) {
        this.kpiService = kpiService;
    }

    @GetMapping("/kpis")
    @PreAuthorize("hasRole('ADMIN')")
    public KpiReport kpis() {
        return kpiService.current();
    }
}
