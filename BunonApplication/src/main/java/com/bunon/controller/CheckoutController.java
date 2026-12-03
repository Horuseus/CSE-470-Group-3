package com.bunon.controller;

import com.bunon.model.Cart;
import com.bunon.model.Order;
import com.bunon.model.User;
import com.bunon.repository.UserRepository;
import com.bunon.service.CartService;
import com.bunon.service.CheckoutService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** F10 - cart and multi-weaver checkout (customers only, see SecurityConfig). */
@Controller
public class CheckoutController {

    private final CartService cartService;
    private final CheckoutService checkoutService;
    private final UserRepository userRepository;

    public CheckoutController(CartService cartService, CheckoutService checkoutService, UserRepository userRepository) {
        this.cartService = cartService;
        this.checkoutService = checkoutService;
        this.userRepository = userRepository;
    }

    @GetMapping("/cart")
    public String cart(Authentication auth, Model model) {
        model.addAttribute("cart", cartService.cartFor(auth.getName()));
        return "cart";
    }

    @PostMapping("/cart/add")
    public String add(@RequestParam Long productId, @RequestParam(defaultValue = "1") int quantity,
                      Authentication auth, RedirectAttributes ra) {
        try {
            cartService.addProduct(auth.getName(), productId, quantity);
            ra.addFlashAttribute("message", "Added to your cart.");
            return "redirect:/cart";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/passport/" + productId;
        }
    }

    @PostMapping("/cart/items/{id}/quantity")
    public String quantity(@PathVariable Long id, @RequestParam int quantity, Authentication auth, RedirectAttributes ra) {
        try {
            cartService.setQuantity(auth.getName(), id, quantity);
            ra.addFlashAttribute("message", "Cart updated.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/cart/items/{id}/remove")
    public String remove(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        try {
            cartService.remove(auth.getName(), id);
            ra.addFlashAttribute("message", "Item removed.");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cart";
    }

    @GetMapping("/checkout")
    public String checkout(Authentication auth, Model model, RedirectAttributes ra) {
        Cart cart = cartService.cartFor(auth.getName());
        if (cart.isEmpty()) {
            ra.addFlashAttribute("error", "Your cart is empty.");
            return "redirect:/cart";
        }
        User me = userRepository.findByEmail(auth.getName()).orElseThrow();
        model.addAttribute("cart", cart);
        model.addAttribute("summary", checkoutService.preview(cart));
        model.addAttribute("address", me.getDeliveryAddress());
        model.addAttribute("commissionPercent", (int) Math.round(CheckoutService.COMMISSION_RATE * 100));
        return "checkout";
    }

    @PostMapping("/checkout")
    public String place(@RequestParam String address, @RequestParam(required = false) String note,
                        Authentication auth, RedirectAttributes ra) {
        try {
            Order order = checkoutService.placeOrder(auth.getName(), address, note);
            int parts = order.getSubOrders().size();
            ra.addFlashAttribute("message", "Order placed. It was split into " + parts
                    + (parts == 1 ? " order" : " orders, one for each weaver") + ".");
            return "redirect:/orders/" + order.getId();
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/checkout";
        }
    }
}
