package com.bunon.controller;

import com.bunon.model.Cart;
import com.bunon.model.Role;
import com.bunon.model.User;
import com.bunon.repository.CartRepository;
import com.bunon.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Runs before EVERY controller and adds the logged-in user to the model under the name "me".
 * That is how the header on every page can show your name and profile picture.
 * "me" is null when nobody is logged in.
 */
@ControllerAdvice
public class GlobalModelAdvice {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;

    public GlobalModelAdvice(UserRepository userRepository, CartRepository cartRepository) {
        this.userRepository = userRepository;
        this.cartRepository = cartRepository;
    }

    @ModelAttribute("me")
    public User currentUser(Authentication auth) {
        if (auth == null || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return userRepository.findByEmail(auth.getName()).orElse(null);
    }

    /** Number of items in the customer's cart, shown next to "Cart" in the header. 0 for everyone else. */
    @ModelAttribute("cartCount")
    public int cartCount(Authentication auth) {
        User me = currentUser(auth);
        if (me == null || me.getRole() != Role.CUSTOMER) {
            return 0;
        }
        return cartRepository.findByCustomerId(me.getId()).map(Cart::getItemCount).orElse(0);
    }
}
