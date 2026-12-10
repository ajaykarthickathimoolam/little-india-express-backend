package com.littleindiaexpress.reporting.api.controller;

import com.littleindiaexpress.reporting.application.dto.CodReportRow;
import com.littleindiaexpress.reporting.application.dto.DailySalesResponse;
import com.littleindiaexpress.reporting.application.dto.DashboardResponse;
import com.littleindiaexpress.reporting.application.port.in.GetDashboardUseCase;
import com.littleindiaexpress.reporting.application.port.in.GetReportsUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/reporting")
public class AdminReportingController {

    private final GetDashboardUseCase dashboard;
    private final GetReportsUseCase reports;

    public AdminReportingController(GetDashboardUseCase dashboard, GetReportsUseCase reports) {
        this.dashboard = dashboard;
        this.reports = reports;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return dashboard.dashboard();
    }

    @GetMapping("/sales")
    public List<DailySalesResponse> sales(@RequestParam(defaultValue = "14") int days) {
        return reports.salesByDay(days);
    }

    @GetMapping("/cod")
    public List<CodReportRow> cod(@RequestParam(defaultValue = "50") int limit) {
        return reports.codOpenItems(limit);
    }
}
