package com.bunon.controller;

import com.bunon.model.GroupBuyRequest;
import com.bunon.model.Material;
import com.bunon.model.MaterialPrice;
import com.bunon.model.Weaver;
import com.bunon.repository.GroupBuyRequestRepository;
import com.bunon.repository.MaterialPriceRepository;
import com.bunon.repository.MaterialRepository;
import com.bunon.service.CurrentWeaverService;
import com.bunon.service.PriceTrackerService;
import com.bunon.service.PriceTrackerService.Trend;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** F13 - Raw Material Price Tracker (cooperative members only, see SecurityConfig). */
@Controller
public class PriceTrackerController {

    /** One bar of the price chart. height is a percentage of the chart height. */
    public record Bar(String label, String value, int height, boolean latest) { }

    private static final int BARS = 12;

    private final PriceTrackerService trackerService;
    private final MaterialRepository materialRepository;
    private final MaterialPriceRepository priceRepository;
    private final GroupBuyRequestRepository requestRepository;
    private final CurrentWeaverService currentWeaver;

    public PriceTrackerController(PriceTrackerService trackerService, MaterialRepository materialRepository,
                                  MaterialPriceRepository priceRepository, GroupBuyRequestRepository requestRepository,
                                  CurrentWeaverService currentWeaver) {
        this.trackerService = trackerService;
        this.materialRepository = materialRepository;
        this.priceRepository = priceRepository;
        this.requestRepository = requestRepository;
        this.currentWeaver = currentWeaver;
    }

    @GetMapping("/price-tracker")
    public String page(@RequestParam(required = false) Long materialId, Model model) {
        Weaver member = currentWeaver.get();
        List<Material> materials = materialRepository.findAllByOrderByNameAsc();
        List<Trend> trends = trackerService.trends();

        Material selected = null;
        if (materialId != null) {
            selected = materialRepository.findById(materialId).orElse(null);
        }
        if (selected == null) {
            for (Trend t : trends) {
                if (t.latest() != null) {
                    selected = t.material();
                    break;
                }
            }
        }

        if (selected != null) {
            Trend trend = trackerService.trendFor(selected);
            List<MaterialPrice> history = priceRepository.findByMaterialIdOrderByRecordedOnDescIdDesc(selected.getId());
            model.addAttribute("selected", selected);
            model.addAttribute("trend", trend);
            model.addAttribute("history", history);
            model.addAttribute("bars", bars(history));
            model.addAttribute("suggest", trackerService.suggestsGroupBuy(trend));
            model.addAttribute("hasActive", trackerService.hasActiveGroupBuy(selected.getId()));
        }

        model.addAttribute("selectedId", selected == null ? null : selected.getId());
        model.addAttribute("materials", materials);
        model.addAttribute("trends", trends);
        model.addAttribute("dropCount", trends.stream().filter(Trend::drop).count());
        model.addAttribute("openGroupBuys", requestRepository.countByStatusAndDeadlineGreaterThanEqual(
                GroupBuyRequest.OPEN, LocalDate.now()));
        model.addAttribute("categories", Material.CATEGORY_LABELS);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("myId", member.getId());
        return "price-tracker";
    }

    @PostMapping("/price-tracker/materials")
    public String addMaterial(@RequestParam String name, @RequestParam String category,
                              @RequestParam String unit, RedirectAttributes ra) {
        try {
            Material material = trackerService.addMaterial(name, category, unit);
            ra.addFlashAttribute("message", "\"" + material.getName() + "\" added. Record its first price below.");
            return "redirect:/price-tracker?materialId=" + material.getId();
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/price-tracker";
        }
    }

    @PostMapping("/price-tracker/prices")
    public String record(@RequestParam Long materialId, @RequestParam double pricePerUnit,
                         @RequestParam(required = false) String supplier,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate recordedOn,
                         RedirectAttributes ra) {
        try {
            trackerService.recordPrice(currentWeaver.get(), materialId, pricePerUnit, supplier, recordedOn);
            ra.addFlashAttribute("message", "Price recorded.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/price-tracker?materialId=" + materialId;
    }

    @PostMapping("/price-tracker/prices/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            Long materialId = trackerService.deletePrice(currentWeaver.get(), id);
            ra.addFlashAttribute("message", "Price removed.");
            return "redirect:/price-tracker?materialId=" + materialId;
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/price-tracker";
        }
    }

    // history is newest first; the chart shows the latest prices from left (oldest) to right (newest)
    private List<Bar> bars(List<MaterialPrice> history) {
        List<MaterialPrice> shown = new ArrayList<>(history.subList(0, Math.min(history.size(), BARS)));
        Collections.reverse(shown);
        double min = Double.MAX_VALUE;
        double max = 0;
        for (MaterialPrice p : shown) {
            min = Math.min(min, p.getPricePerUnit());
            max = Math.max(max, p.getPricePerUnit());
        }
        DateTimeFormatter day = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);
        List<Bar> bars = new ArrayList<>();
        for (int i = 0; i < shown.size(); i++) {
            MaterialPrice p = shown.get(i);
            int height = max == min ? 60 : (int) Math.round(25 + (p.getPricePerUnit() - min) / (max - min) * 75);
            bars.add(new Bar(p.getRecordedOn().format(day), String.format(Locale.ROOT, "%.0f", p.getPricePerUnit()),
                    height, i == shown.size() - 1));
        }
        return bars;
    }
}
