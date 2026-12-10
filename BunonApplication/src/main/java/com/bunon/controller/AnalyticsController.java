package com.bunon.controller;

import com.bunon.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

/**
 * F19 - the administrator's income impact dashboard at /admin/analytics.
 * Everything under /admin/** is ADMIN only (see SecurityConfig). The numbers are worked out in AnalyticsService.
 */
@Controller
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/admin/analytics")
    public String dashboard(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                            Model model) {
        LocalDate start = from != null ? from : analyticsService.defaultFrom();
        LocalDate end = to != null ? to : LocalDate.now();
        try {
            model.addAttribute("analysis", analyticsService.analyze(start, end));
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            start = analyticsService.defaultFrom();
            end = LocalDate.now();
            model.addAttribute("analysis", analyticsService.analyze(start, end));
        }
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("baselines", analyticsService.baselines());
        model.addAttribute("districts", analyticsService.districtChoices());
        model.addAttribute("reports", analyticsService.reports());
        model.addAttribute("defaultMargin", (int) AnalyticsService.DEFAULT_MARGIN);
        return "admin-analytics";
    }

    @PostMapping("/admin/analytics/baseline")
    public String saveBaseline(@RequestParam String district, @RequestParam double marginPercent,
                               Authentication auth, RedirectAttributes ra) {
        try {
            analyticsService.setBaseline(district, marginPercent, auth.getName());
            ra.addFlashAttribute("message", "Middleman baseline saved.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/analytics";
    }

    @PostMapping("/admin/analytics/reports")
    public String saveReport(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                             @RequestParam(required = false) String notes,
                             Authentication auth, RedirectAttributes ra) {
        try {
            analyticsService.saveReport(from, to, notes, auth.getName());
            ra.addFlashAttribute("message", "Report saved.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/analytics?from=" + from + "&to=" + to;
    }
}