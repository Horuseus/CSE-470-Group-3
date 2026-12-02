package com.bunon.controller;

import com.bunon.model.Dispute;
import com.bunon.model.DisputeResolution;
import com.bunon.model.User;
import com.bunon.repository.DisputeRepository;
import com.bunon.repository.UserRepository;
import com.bunon.service.DisputeService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** F20 - customers file complaints at /disputes; administrators review and resolve them at /admin/disputes. */
@Controller
public class DisputeController {

    private final DisputeService disputeService;
    private final DisputeRepository disputeRepository;
    private final UserRepository userRepository;

    public DisputeController(DisputeService disputeService, DisputeRepository disputeRepository,
                             UserRepository userRepository) {
        this.disputeService = disputeService;
        this.disputeRepository = disputeRepository;
        this.userRepository = userRepository;
    }

    // ---------------- Customer ----------------

    @GetMapping("/disputes")
    public String mine(Authentication auth, Model model) {
        User me = userRepository.findByEmail(auth.getName()).orElseThrow();
        model.addAttribute("disputes", disputeRepository.findByCustomerIdOrderByFiledOnDesc(me.getId()));
        model.addAttribute("categories", Dispute.CATEGORY_LABELS);
        return "disputes";
    }

    @PostMapping("/disputes")
    public String file(@RequestParam String category, @RequestParam String description,
                       @RequestParam(required = false) Long subOrderId,
                       Authentication auth, RedirectAttributes ra) {
        try {
            disputeService.file(auth.getName(), category, description, subOrderId);
            ra.addFlashAttribute("message", "Your complaint was sent. We will review it and write back here.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/disputes";
    }

    // ---------------- Administrator ----------------

    @GetMapping("/admin/disputes")
    public String queue(Model model) {
        model.addAttribute("disputes", disputeRepository.findAllByOrderByFiledOnDesc());
        return "admin-disputes";
    }

    @GetMapping("/admin/disputes/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("dispute", disputeRepository.findById(id).orElseThrow());
        model.addAttribute("decisions", DisputeResolution.DECISION_LABELS);
        return "admin-dispute-detail";
    }

    @PostMapping("/admin/disputes/{id}/review")
    public String startReview(@PathVariable Long id, RedirectAttributes ra) {
        try {
            disputeService.startReview(id);
            ra.addFlashAttribute("message", "Complaint moved to review.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/disputes/" + id;
    }

    @PostMapping("/admin/disputes/{id}/resolve")
    public String resolve(@PathVariable Long id, @RequestParam String decision, @RequestParam String notes,
                          Authentication auth, RedirectAttributes ra) {
        try {
            disputeService.resolve(id, decision, notes, auth.getName());
            ra.addFlashAttribute("message", "Resolution recorded.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/disputes/" + id;
    }
}