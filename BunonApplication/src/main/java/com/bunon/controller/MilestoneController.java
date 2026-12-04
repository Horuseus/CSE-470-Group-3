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
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

/**
 * F8: Lets customers view order progress and lets weavers update milestone stages.
 */
@Controller
public class MilestoneController {

    private final MilestoneService milestoneService;
    private final OrderRepository orderRepository;
    private final SubOrderRepository subOrderRepository;
    private final LoomRepository loomRepository;
    private final UserRepository userRepository;
    private final CurrentWeaverService currentWeaver;

    public MilestoneController(MilestoneService milestoneService,
                               OrderRepository orderRepository,
                               SubOrderRepository subOrderRepository,
                               LoomRepository loomRepository,
                               UserRepository userRepository,
                               CurrentWeaverService currentWeaver) {
        this.milestoneService = milestoneService;
        this.orderRepository = orderRepository;
        this.subOrderRepository = subOrderRepository;
        this.loomRepository = loomRepository;
        this.userRepository = userRepository;
        this.currentWeaver = currentWeaver;
    }

    // Customer Page 1: List all orders placed by the logged-in customer
    @GetMapping("/orders")
    public String customerOrders(Principal principal, Model model) {
        User customer = userRepository.findByEmail(principal.getName()).orElseThrow();
        List<Order> orders = orderRepository.findByCustomerIdOrderByPlacedOnDesc(customer.getId());
        model.addAttribute("orders", orders);
        return "orders";
    }

    // Customer Page 2: View details and milestone progress of one order
    @GetMapping("/orders/{id}")
    public String customerOrderDetail(@PathVariable Long id, Principal principal, Model model) {
        User customer = userRepository.findByEmail(principal.getName()).orElseThrow();
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found."));

        // Make sure customers can only view their own orders
        if (!order.getCustomer().getId().equals(customer.getId())) {
            throw new IllegalArgumentException("You do not have access to this order.");
        }

        model.addAttribute("order", order);
        return "order-detail";
    }

    // Weaver Page 1: List all SubOrders assigned to the logged-in weaver
    @GetMapping("/weaver/orders")
    public String weaverOrders(Model model) {
        Weaver weaver = currentWeaver.get();
        List<SubOrder> subOrders = subOrderRepository.findByWeaverIdOrderByIdDesc(weaver.getId());
        model.addAttribute("subOrders", subOrders);
        return "weaver-orders";
    }

    // Weaver Page 2: View one SubOrder and its 4 production milestones
    @GetMapping("/weaver/orders/{id}")
    public String weaverOrderDetail(@PathVariable Long id, Model model) {
        SubOrder sub = milestoneService.ownedSubOrder(id);
        List<Loom> looms = loomRepository.findByWeaverId(sub.getWeaver().getId());

        model.addAttribute("sub", sub);
        model.addAttribute("looms", looms);
        return "weaver-order-detail";
    }

    // Weaver Action: Update the status of a production stage (IN_PROGRESS or COMPLETED)
    @PostMapping("/weaver/orders/{subOrderId}/milestones/{milestoneId}")
    public String updateMilestone(@PathVariable Long subOrderId,
                                  @PathVariable Long milestoneId,
                                  @RequestParam String status,
                                  @RequestParam(required = false) String note,
                                  RedirectAttributes redirectAttributes) {
        try {
            milestoneService.update(subOrderId, milestoneId, status, note);
            redirectAttributes.addFlashAttribute("msg", "Production stage updated.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/weaver/orders/" + subOrderId;
    }

    // Weaver Action: Assign a Loom and required hours to a SubOrder (connects F8 with F1)
    @PostMapping("/weaver/orders/{subOrderId}/loom")
    public String assignLoom(@PathVariable Long subOrderId,
                             @RequestParam Long loomId,
                             @RequestParam int hours,
                             RedirectAttributes redirectAttributes) {
        try {
            milestoneService.assignLoom(subOrderId, loomId, hours);
            redirectAttributes.addFlashAttribute("msg", "Loom assigned to order.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/weaver/orders/" + subOrderId;
    }
}