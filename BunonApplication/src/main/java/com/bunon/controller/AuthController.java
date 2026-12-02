package com.bunon.controller;

import com.bunon.model.Role;
import com.bunon.model.User;
import com.bunon.model.Weaver;
import com.bunon.repository.WeaverRepository;
import com.bunon.service.UserService;
import com.bunon.service.VerificationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Login and sign-up pages.
 * Logging in itself is handled by Spring Security (see SecurityConfig): it checks the email and password
 * and then sends the user to /dashboard. We only need to show the page.
 */
@Controller
public class AuthController {

    private final UserService userService;
    private final VerificationService verificationService;     // NEW (F16)
    private final WeaverRepository weaverRepository;           // NEW (F16)

    public AuthController(UserService userService, VerificationService verificationService,
                          WeaverRepository weaverRepository) {
        this.userService = userService;
        this.verificationService = verificationService;
        this.weaverRepository = weaverRepository;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    // "?role=CUSTOMER" in the address pre-selects that account type
    @GetMapping("/signup")
    public String signupPage(@RequestParam(defaultValue = "WEAVER") String role, Model model) {
        model.addAttribute("role", role);
        return "signup";
    }

    @PostMapping("/signup")
    public String signup(@RequestParam String role, @RequestParam String name, @RequestParam String username,
                         @RequestParam String email,
                         @RequestParam(required = false) String phone,
                         @RequestParam String password, @RequestParam String confirmPassword,
                         @RequestParam(required = false) String district,
                         @RequestParam(required = false) String specialization,
                         @RequestParam(required = false) String deliveryAddress,
                         @RequestParam(required = false) String nidNumber,              // NEW (F16)
                         @RequestParam(required = false) MultipartFile nidImage,        // NEW (F16)
                         Model model, RedirectAttributes ra) {
        try {
            if (!password.equals(confirmPassword)) {
                throw new IllegalArgumentException("The two passwords do not match.");
            }
            Role chosen = Role.valueOf(role);
            boolean isWeaverType = chosen == Role.WEAVER || chosen == Role.COOPERATIVE_MEMBER;
            if (isWeaverType) {
                verificationService.validateSubmission(nidNumber, nidImage);   // check BEFORE creating the account
            }

            User user = userService.register(chosen, name, username, email, phone, password, district, specialization, deliveryAddress);

            if (isWeaverType) {
                Weaver weaver = weaverRepository.findByUserEmail(user.getEmail()).orElseThrow();
                verificationService.submit(weaver, nidNumber, nidImage);
            }
            ra.addFlashAttribute("message", isWeaverType
                    ? "Account created. An administrator will check your NID. Please log in."
                    : "Account created. Please log in.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            // Show the form again with a message, keeping what the person typed (but not the passwords)
            model.addAttribute("error", e.getMessage());
            model.addAttribute("role", role);
            model.addAttribute("name", name);
            model.addAttribute("username", username);
            model.addAttribute("email", email);
            model.addAttribute("phone", phone);
            model.addAttribute("district", district);
            model.addAttribute("specialization", specialization);
            model.addAttribute("deliveryAddress", deliveryAddress);
            model.addAttribute("nidNumber", nidNumber);
            return "signup";
        }
    }
}