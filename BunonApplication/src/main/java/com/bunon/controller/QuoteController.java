package com.bunon.controller;

import com.bunon.model.CustomRequest;
import com.bunon.model.Quote;
import com.bunon.model.Weaver;
import com.bunon.repository.CustomRequestRepository;
import com.bunon.repository.QuoteRepository;
import com.bunon.service.CurrentWeaverService;
import com.bunon.service.CustomOrderService;
import com.bunon.service.MatchingService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.List;

/**
 * F6 - Custom Order Quotes & Weaver Matching.
 * Weavers see matching requests at /quote-requests and send quotes; customers accept a quote from their request page.
 */
@Controller
public class QuoteController {

    /** One line of the weaver's list: a request, how well the weaver matches it, and the weaver's own quote (if any). */
    public record Row(CustomRequest request, MatchingService.Match match, Quote quote) { }

    private final CustomRequestRepository requestRepository;
    private final QuoteRepository quoteRepository;
    private final MatchingService matchingService;
    private final CustomOrderService customOrderService;
    private final CurrentWeaverService currentWeaver;

    public QuoteController(CustomRequestRepository requestRepository, QuoteRepository quoteRepository,
                           MatchingService matchingService, CustomOrderService customOrderService,
                           CurrentWeaverService currentWeaver) {
        this.requestRepository = requestRepository;
        this.quoteRepository = quoteRepository;
        this.matchingService = matchingService;
        this.customOrderService = customOrderService;
        this.currentWeaver = currentWeaver;
    }

    // ---------------- Weaver / cooperative member ----------------

    @GetMapping("/quote-requests")
    public String list(Model model) {
        Weaver me = currentWeaver.get();
        List<Row> rows = new ArrayList<>();
        for (CustomRequest request : requestRepository.findByStatusOrderByRequiredByAsc(CustomRequest.OPEN)) {
            MatchingService.Match match = matchingService.evaluate(request, me);
            Quote mine = quoteRepository.findByRequestIdAndWeaverId(request.getId(), me.getId()).orElse(null);
            if (match != null || mine != null) {
                rows.add(new Row(request, match, mine));
            }
        }
        model.addAttribute("rows", rows);
        model.addAttribute("myQuotes", quoteRepository.findByWeaverIdOrderBySentOnDesc(me.getId()));
        return "quote-requests";
    }

    @GetMapping("/quote-requests/{id}")
    public String detail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        Weaver me = currentWeaver.get();
        CustomRequest request = requestRepository.findById(id).orElse(null);
        Quote mine = request == null ? null : quoteRepository.findByRequestIdAndWeaverId(id, me.getId()).orElse(null);
        MatchingService.Match match = request == null ? null : matchingService.evaluate(request, me);
        if (request == null || (match == null && mine == null)) {
            ra.addFlashAttribute("error", "That request is not available for you.");
            return "redirect:/quote-requests";
        }
        model.addAttribute("customRequest", request);
        model.addAttribute("match", match);
        model.addAttribute("quote", mine);
        return "quote-request-detail";
    }

    @PostMapping("/quote-requests/{id}/quote")
    public String sendQuote(@PathVariable Long id, @RequestParam(required = false) Double unitPrice,
                            @RequestParam(required = false) Integer estimatedDays,
                            @RequestParam(required = false) String message, RedirectAttributes ra) {
        try {
            customOrderService.sendQuote(currentWeaver.get(), id, unitPrice, estimatedDays, message);
            ra.addFlashAttribute("message", "Your quote was sent to the customer.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/quote-requests/" + id;
    }

    // ---------------- Customer ----------------

    @PostMapping("/custom-requests/{id}/quotes/{quoteId}/accept")
    public String accept(@PathVariable Long id, @PathVariable Long quoteId, Authentication auth, RedirectAttributes ra) {
        try {
            customOrderService.acceptQuote(auth.getName(), id, quoteId);
            ra.addFlashAttribute("message", "Quote accepted and added to your cart. Check out to place the order.");
            return "redirect:/cart";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/custom-requests/" + id;
        }
    }
}
