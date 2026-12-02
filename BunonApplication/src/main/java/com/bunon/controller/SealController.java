package com.bunon.controller;

import com.bunon.model.CraftSeal;
import com.bunon.repository.CraftSealRepository;
import com.bunon.repository.ProductRepository;
import com.bunon.repository.WeaverRepository;
import com.bunon.service.SealService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** F17 - administrators award and revoke craft seals. Everything under /admin/** is ADMIN only (see SecurityConfig). */
@Controller
public class SealController {

    private final SealService sealService;
    private final CraftSealRepository sealRepository;
    private final WeaverRepository weaverRepository;
    private final ProductRepository productRepository;

    public SealController(SealService sealService, CraftSealRepository sealRepository,
                          WeaverRepository weaverRepository, ProductRepository productRepository) {
        this.sealService = sealService;
        this.sealRepository = sealRepository;
        this.weaverRepository = weaverRepository;
        this.productRepository = productRepository;
    }

    @GetMapping("/admin/seals")
    public String page(Model model) {
        model.addAttribute("seals", sealRepository.findAllByOrderByIdDesc());
        model.addAttribute("weavers", weaverRepository.findByVerificationStatus("VERIFIED"));
        model.addAttribute("products", productRepository.findAll().stream()
                .filter(p -> p.getWeaver() != null && p.getWeaver().isVerified()).toList());
        model.addAttribute("levels", CraftSeal.LEVELS);
        return "admin-seals";
    }

    @PostMapping("/admin/seals/weaver")
    public String awardWeaver(@RequestParam Long weaverId, @RequestParam String level, @RequestParam String evidence,
                              Authentication auth, RedirectAttributes ra) {
        try {
            sealService.assignToWeaver(weaverId, level, evidence, auth.getName());
            ra.addFlashAttribute("message", "Seal awarded to the weaver.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/seals";
    }

    @PostMapping("/admin/seals/product")
    public String awardProduct(@RequestParam Long productId, @RequestParam String level, @RequestParam String evidence,
                               Authentication auth, RedirectAttributes ra) {
        try {
            sealService.assignToProduct(productId, level, evidence, auth.getName());
            ra.addFlashAttribute("message", "Seal awarded to the product.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/seals";
    }

    @PostMapping("/admin/seals/{id}/revoke")
    public String revoke(@PathVariable Long id, @RequestParam String reason, RedirectAttributes ra) {
        try {
            sealService.revoke(id, reason);
            ra.addFlashAttribute("message", "Seal revoked.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/seals";
    }
}