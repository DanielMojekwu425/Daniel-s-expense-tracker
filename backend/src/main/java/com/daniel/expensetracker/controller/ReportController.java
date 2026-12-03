package com.daniel.expensetracker.controller;

import com.daniel.expensetracker.common.SecurityUtils;
import com.daniel.expensetracker.dto.ReportDtos.CategoryBreakdownItem;
import com.daniel.expensetracker.dto.ReportDtos.OverviewResponse;
import com.daniel.expensetracker.dto.ReportDtos.PeriodSummaryResponse;
import com.daniel.expensetracker.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/overview")
    public OverviewResponse overview() {
        return reportService.getOverview(SecurityUtils.currentUserId());
    }

    @GetMapping("/periods")
    public PeriodSummaryResponse periods(
            @RequestParam(defaultValue = "day") String granularity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(required = false) Long accountId
    ) {
        return reportService.getPeriodSummary(
                SecurityUtils.currentUserId(),
                granularity,
                from,
                to,
                accountId
        );
    }

    @GetMapping("/categories")
    public List<CategoryBreakdownItem> categoryBreakdown(
            @RequestParam(defaultValue = "expense") String type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to
    ) {
        return reportService.getCategoryBreakdown(SecurityUtils.currentUserId(), type, from, to);
    }
}
