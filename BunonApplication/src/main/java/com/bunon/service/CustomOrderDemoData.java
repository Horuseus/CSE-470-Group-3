package com.bunon.service;

import com.bunon.model.CustomRequest;
import com.bunon.model.User;
import com.bunon.repository.CustomRequestRepository;
import com.bunon.repository.UserRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Demo data for F7/F6: one open request from the demo customer so the demo weaver has something to quote. */
@Component
public class CustomOrderDemoData {

    private final CustomRequestRepository requestRepository;
    private final UserRepository userRepository;

    public CustomOrderDemoData(CustomRequestRepository requestRepository, UserRepository userRepository) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
    }

    public void seed() {
        if (requestRepository.count() > 0) {
            return;
        }
        User customer = userRepository.findByEmail("customer@bunon.test").orElse(null);
        if (customer == null) {
            return;
        }
        requestRepository.save(new CustomRequest(customer, "Wedding Jamdani sarees",
                "Two Jamdani sarees with a floral border in deep red and gold for a family wedding.",
                "Saree", "Jamdani", "Deep red and gold", "Cotton and muslin", 2, 20000,
                LocalDate.now().plusDays(45), "Tangail"));
    }
}
