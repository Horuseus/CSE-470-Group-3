package com.bunon.controller;

import com.bunon.model.SubOrder;
import com.bunon.repository.ShipmentRepository;
import com.bunon.repository.SubOrderRepository;
import com.bunon.service.ShipmentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

/**
 * F18 - administrators dispatch finished orders, get a courier recommendation and watch for late parcels.
 * Everything under /admin/** is ADMIN only (see SecurityConfig). The controller has no business logic: ShipmentService does the work.
 */
@Controller
public class ShipmentController {

    private final ShipmentService shipmentService;
    private final ShipmentRepository shipmentRepository;
    private final SubOrderRepository subOrderRepository;

    public ShipmentController(ShipmentService shipmentService, ShipmentRepository shipmentRepository,
                              SubOrderRepository subOrderRepository) {
        this.shipmentService = shipmentService;
        this.shipmentRepository = shipmentRepository;
        this.subOrderRepository = subOrderRepository;
    }

    @GetMapping("/admin/shipments")
    public String page(Model model) {
        model.addAttribute("alerts", shipmentService.alerts());
        model.addAttribute("ready", shipmentService.readyToDispatch());
        model.addAttribute("shipments", shipmentRepository.findAllByOrderByIdDesc());
        model.addAttribute("stats", shipmentService.courierStats());
        model.addAttribute("today", LocalDate.now());
        return "admin-shipments";
    }

    @GetMapping("/admin/shipments/dispatch/{subOrderId}")
    public String dispatchForm(@PathVariable Long subOrderId, Model model, RedirectAttributes ra) {
        SubOrder sub = subOrderRepository.findById(subOrderId).orElse(null);
        if (sub == null || sub.getOrder() == null) {
            ra.addFlashAttribute("error", "We could not find that order.");
            return "redirect:/admin/shipments";
        }
        if (shipmentRepository.existsBySubOrderId(subOrderId)) {
            ra.addFlashAttribute("error", "A parcel was already recorded for this order.");
            return "redirect:/admin/shipments";
        }
        model.addAttribute("sub", sub);
        model.addAttribute("advice", shipmentService.recommend(sub));
        model.addAttribute("today", LocalDate.now());
        return "admin-dispatch";
    }

    @PostMapping("/admin/shipments")
    public String dispatch(@RequestParam Long subOrderId, @RequestParam Long courierId,
                           @RequestParam String trackingNumber,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dispatchedOn,
                           Authentication auth, RedirectAttributes ra) {
        try {
            shipmentService.dispatch(subOrderId, courierId, trackingNumber, dispatchedOn, auth.getName());
            ra.addFlashAttribute("message", "Parcel recorded for order #" + subOrderId + ".");
            return "redirect:/admin/shipments";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/shipments/dispatch/" + subOrderId;
        }
    }

    @PostMapping("/admin/shipments/{id}/status")
    public String updateStatus(@PathVariable Long id, @RequestParam String status,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate deliveredOn,
                               RedirectAttributes ra) {
        try {
            shipmentService.updateStatus(id, status, deliveredOn);
            ra.addFlashAttribute("message", "Parcel status updated.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/shipments";
    }
}