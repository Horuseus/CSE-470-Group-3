package com.bunon.controller;

import com.bunon.model.VerificationApplication;
import com.bunon.model.Weaver;
import com.bunon.repository.VerificationApplicationRepository;
import com.bunon.service.CurrentWeaverService;
import com.bunon.service.FileStorageService;
import com.bunon.service.VerificationService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.Files;
import java.nio.file.Path;

/** F16 - weaver side: /verification (see status, send or re-send NID). Admin side: /admin/verification/** (review queue). */
@Controller
public class VerificationController {

    private final VerificationService service;
    private final VerificationApplicationRepository repository;
    private final CurrentWeaverService currentWeaver;
    private final FileStorageService storage;

    public VerificationController(VerificationService service, VerificationApplicationRepository repository,
                                  CurrentWeaverService currentWeaver, FileStorageService storage) {
        this.service = service;
        this.repository = repository;
        this.currentWeaver = currentWeaver;
        this.storage = storage;
    }

    // ---------------- Weaver / cooperative member ----------------

    @GetMapping("/verification")
    public String mine(Model model) {
        Weaver weaver = currentWeaver.get();
        model.addAttribute("weaver", weaver);
        model.addAttribute("status", weaver.getVerificationStatus());
        model.addAttribute("canSubmit", service.canSubmit(weaver));
        model.addAttribute("applications", repository.findByWeaverIdOrderBySubmittedOnDesc(weaver.getId()));
        return "verification";
    }

    @PostMapping("/verification")
    public String submit(@RequestParam String nidNumber,
                         @RequestParam(required = false) MultipartFile nidImage, RedirectAttributes ra) {
        try {
            service.submit(currentWeaver.get(), nidNumber, nidImage);
            ra.addFlashAttribute("message", "Your NID was sent. An administrator will review it soon.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/verification";
    }

    // ---------------- Administrator (see SecurityConfig: /admin/** is ADMIN only) ----------------

    @GetMapping("/admin/verification")
    public String queue(Model model) {
        model.addAttribute("pending", repository.findByStatusOrderBySubmittedOnAsc(VerificationApplication.PENDING));
        model.addAttribute("reviewed", repository.findAllByOrderBySubmittedOnDesc().stream()
                .filter(a -> !VerificationApplication.PENDING.equals(a.getStatus())).toList());
        return "admin-verification";
    }

    @GetMapping("/admin/verification/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("app", repository.findById(id).orElseThrow());
        return "admin-verification-detail";
    }

    // NID photos are private: they are NOT under /uploads, only this admin-only address can show them.
    @GetMapping("/admin/verification/{id}/nid-image")
    public ResponseEntity<Resource> nidImage(@PathVariable Long id) {
        VerificationApplication app = repository.findById(id).orElseThrow();
        if (app.getNidImage() == null) {
            return ResponseEntity.notFound().build();
        }
        Path file = storage.privatePath(app.getNidImage());
        if (!Files.exists(file)) {
            return ResponseEntity.notFound().build();
        }
        String name = file.getFileName().toString().toLowerCase();
        MediaType type = name.endsWith(".png") ? MediaType.IMAGE_PNG
                : name.endsWith(".gif") ? MediaType.IMAGE_GIF : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(type).header("Cache-Control", "no-store")
                .body(new FileSystemResource(file));
    }

    @PostMapping("/admin/verification/{id}/decision")
    public String decide(@PathVariable Long id, @RequestParam String action,
                         @RequestParam(required = false) String note,
                         Authentication auth, RedirectAttributes ra) {
        try {
            service.decide(id, action, note, auth.getName());
            ra.addFlashAttribute("message", "Decision saved.");
            return "redirect:/admin/verification";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin/verification/" + id;
        }
    }
}