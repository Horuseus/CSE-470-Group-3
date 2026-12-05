package com.bunon.controller;

import com.bunon.model.Cart;
import com.bunon.model.Order;
import com.bunon.model.User;
import com.bunon.repository.UserRepository;
import com.bunon.service.CartService;
import com.bunon.service.CheckoutService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/**
 * F10: Handles web requests for the shopping cart and multi-weaver checkout.
 */
@Controller
public class CheckoutController {

    private final CartService cartService;
    private final CheckoutService checkoutService;
    private final UserRepository userRepository;

    public CheckoutController(CartService cartService,
                              CheckoutService checkoutService,
                              UserRepository userRepository) {
        this.cartService = cartService;
        this.checkoutService = checkoutService;
        this.userRepository = userRepository;
    }

    // Page 1: Show the customer's shopping cart
    @GetMapping("/cart")
    public String viewCart(Principal principal, Model model) {
        String email = principal.getName();
        Cart cart = cartService.cartFor(email);
        model.addAttribute("cart", cart);
        return "cart";
    }

    // Action: Add a product to the cart
    @PostMapping("/cart/add")
    public String addToCart(@RequestParam Long productId,
                            @RequestParam(defaultValue = "1") int quantity,
                            Principal principal,
                            RedirectAttributes redirectAttributes) {
        String email = principal.getName();
        try {
            cartService.addProduct(email, productId, quantity);
            redirectAttributes.addFlashAttribute("msg", "Item added to your cart.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/cart";
    }

    // Action: Change the quantity of an item in the cart (matches cart.html)
    @PostMapping("/cart/items/{id}/quantity")
    public String updateCartItem(@PathVariable("id") Long itemId,
                                 @RequestParam int quantity,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        String email = principal.getName();
        try {
            cartService.setQuantity(email, itemId, quantity);
            redirectAttributes.addFlashAttribute("msg", "Quantity updated.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/cart";
    }

    // Action: Remove an item from the cart (matches cart.html)
    @PostMapping("/cart/items/{id}/remove")
    public String removeCartItem(@PathVariable("id") Long itemId,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        String email = principal.getName();
        try {
            cartService.remove(email, itemId);
            redirectAttributes.addFlashAttribute("msg", "Item removed from your cart.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/cart";
    }

    // Page 2: Show the checkout page with the per-weaver split preview
    @GetMapping("/checkout")
    public String checkoutPage(Principal principal, Model model, RedirectAttributes redirectAttributes) {
        String email = principal.getName();
        User user = userRepository.findByEmail(email).orElseThrow();
        Cart cart = cartService.cartFor(email);

        if (cart.isEmpty()) {
            redirectAttributes.addFlashAttribute("err", "Your cart is empty.");
            return "redirect:/cart";
        }

        CheckoutService.Summary summary = checkoutService.preview(cart);

        model.addAttribute("cart", cart);
        model.addAttribute("summary", summary);
        model.addAttribute("user", user);
        model.addAttribute("commissionPercent", 5);
        return "checkout";
    }

    // Action: Place the order (creates Order + SubOrders + Milestones)
    @PostMapping("/checkout")
    public String placeOrder(@RequestParam String address,
                             @RequestParam(required = false) String note,
                             Principal principal,
                             RedirectAttributes redirectAttributes) {
        String email = principal.getName();
        try {
            Order order = checkoutService.placeOrder(email, address, note);
            redirectAttributes.addFlashAttribute("msg", "Order #" + order.getId() + " placed successfully!");
            return "redirect:/orders/" + order.getId();
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("err", e.getMessage());
            return "redirect:/checkout";
        }
    }
}