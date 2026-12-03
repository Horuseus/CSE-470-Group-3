package com.bunon.controller;

import com.bunon.model.Loom;
import com.bunon.model.Order;
import com.bunon.model.SubOrder;
import com.bunon.model.User;
import com.bunon.model.Weaver;
import com.bunon.repository.LoomRepository;
import com.bunon.repository.OrderRepository;
import com.bunon.repository.SubOrderRepository;
import com.bunon.repository.UserRepository;
import com.bunon.service.CurrentWeaverService;
import com.bunon.service.MilestoneService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * F8 - Order Progress Milestone Tracking.
 * Customers follow their orders at /orders; weavers update the stages at /weaver-orders.
 */
@Controller
public class MilestoneController {

    private final OrderRepository orderRepository;
    private final SubOrderRepository subOrderRepository;
    private final LoomRepository loomRepository;
    private final UserRepository userRepository;
    private final MilestoneService milestoneService;
    private final CurrentWeaverService currentWeaver;

    public MilestoneController(OrderRepository orderRepository, SubOrderRepository subOrderRepository,
                               LoomRepository loomRepository, UserRepository userRepository,
                               MilestoneService milestoneService, CurrentWeaverService currentWeaver) {
        this.orderRepository = orderRepository;
        this.subOrderRepository = subOrderRepository;
        this.loomRepository = loomRepository;
        this.userRepository = userRepository;
        this.milestoneService = milestoneService;
        this.currentWeaver = currentWeaver;
    }

    // ---------------- Customer ----------------

    @GetMapping("/orders")
    public String myOrders(Authentication auth, Model model) {
        User me = userRepository.findByEmail(auth.getName()).orElseThrow();
        model.addAttribute("orders", orderRepository.findByCustomerIdOrderByPlacedOnDesc(me.getId()));
        return "orders";
    }

    @GetMapping("/orders/{id}")
    public String orderProgress(@PathVariable Long id, Authentication auth, Model model) {
        Order order = orderRepository.findById(id).orElseThrow();
        if (!order.getCustomer().getEmail().equalsIgnoreCase(auth.getName())) {
            throw new AccessDeniedException("This order belongs to another customer.");
        }
        model.addAttribute("order", order);
        return "order-detail";
    }

    // ---------------- Weaver / cooperative member ----------------

    @GetMapping("/weaver-orders")
    public String weaverOrders(Model model) {
        Weaver me = currentWeaver.get();
        model.addAttribute("subOrders", subOrderRepository.findByWeaverIdOrderByIdDesc(me.getId()));
        return "weaver-orders";
    }

    @GetMapping("/weaver-orders/{id}")
    public String weaverOrder(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            SubOrder sub = milestoneService.ownedSubOrder(id);
            List<Loom> looms = loomRepository.findByWeaverId(currentWeaver.get().getId());
            model.addAttribute("sub", sub);
            model.addAttribute("looms", looms);
            return "weaver-order-detail";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/weaver-orders";
        }
    }

    @PostMapping("/weaver-orders/{id}/milestones/{milestoneId}")
    public String updateMilestone(@PathVariable Long id, @PathVariable Long milestoneId,
                                  @RequestParam String status, @RequestParam(required = false) String note,
                                  RedirectAttributes ra) {
        try {
            milestoneService.update(id, milestoneId, status, note);
            ra.addFlashAttribute("message", "Progress updated. The customer can see it now.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/weaver-orders/" + id;
    }

    @PostMapping("/weaver-orders/{id}/loom")
    public String assignLoom(@PathVariable Long id, @RequestParam Long loomId, @RequestParam int hours,
                             RedirectAttributes ra) {
        try {
            milestoneService.assignLoom(id, loomId, hours);
            ra.addFlashAttribute("message", "Order added to the loom schedule.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/weaver-orders/" + id;
    }
}
