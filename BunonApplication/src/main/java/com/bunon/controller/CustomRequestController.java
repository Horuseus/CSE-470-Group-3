package com.bunon.controller;

import com.bunon.model.CustomRequest;
import com.bunon.model.User;
import com.bunon.repository.CustomRequestRepository;
import com.bunon.repository.UserRepository;
import com.bunon.service.CustomOrderService;
import com.bunon.service.MatchingService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Map;

/** F7 - Custom Weaving Order Requests (customers only, see SecurityConfig). Quotes are handled by QuoteController. */
@Controller
public class CustomRequestController {

    private final CustomOrderService customOrderService;
    private final CustomRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final MatchingService matchingService;

    public CustomRequestController(CustomOrderService customOrderService, CustomRequestRepository requestRepository,
                                   UserRepository userRepository, MatchingService matchingService) {
        this.customOrderService = customOrderService;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.matchingService = matchingService;
    }

    @GetMapping("/custom-requests")
    public String list(Authentication auth, Model model) {
        User me = userRepository.findByEmail(auth.getName()).orElseThrow();
        model.addAttribute("requests", requestRepository.findByCustomerIdOrderByCreatedOnDesc(me.getId()));
        return "custom-requests";
    }

    @GetMapping("/custom-requests/new")
    public String form(Model model) {
        addFormData(model, new HashMap<>());
        return "custom-request-form";
    }

    @PostMapping("/custom-requests")
    public String create(@RequestParam Map<String, String> form, Authentication auth, Model model, RedirectAttributes ra) {
        try {
            CustomRequest request = customOrderService.create(auth.getName(), form.get("title"), form.get("description"),
                    form.get("category"), form.get("weaveType"), form.get("color"), form.get("material"),
                    parseInt(form.get("quantity")), parseDouble(form.get("budget")),
                    parseDate(form.get("requiredBy")), form.get("region"));
            ra.addFlashAttribute("message", "Your request was sent. Matched weavers can now send you quotes.");
            return "redirect:/custom-requests/" + request.getId();
        } catch (IllegalArgumentException e) {
            addFormData(model, form);
            model.addAttribute("error", e.getMessage());
            return "custom-request-form";
        }
    }

    @GetMapping("/custom-requests/{id}")
    public String detail(@PathVariable Long id, Authentication auth, Model model, RedirectAttributes ra) {
        try {
            CustomRequest request = customOrderService.ownedRequest(auth.getName(), id);
            model.addAttribute("customRequest", request);
            model.addAttribute("matches", request.isOpen() ? matchingService.matchesFor(request) : null);
            return "custom-request-detail";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/custom-requests";
        }
    }

    @PostMapping("/custom-requests/{id}/cancel")
    public String cancel(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        try {
            customOrderService.cancel(auth.getName(), id);
            ra.addFlashAttribute("message", "Request cancelled.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/custom-requests/" + id;
    }

    private void addFormData(Model model, Map<String, String> form) {
        model.addAttribute("f", form);
        model.addAttribute("categories", CustomRequest.CATEGORIES);
        model.addAttribute("minDate", LocalDate.now().plusDays(1));
    }

    private Integer parseInt(String value) {
        try {
            return value == null || value.isBlank() ? null : Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Double parseDouble(String value) {
        try {
            return value == null || value.isBlank() ? null : Double.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDate parseDate(String value) {
        try {
            return value == null || value.isBlank() ? null : LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
