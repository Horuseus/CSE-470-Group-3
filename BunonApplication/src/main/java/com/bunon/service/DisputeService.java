package com.bunon.service;

import com.bunon.model.Dispute;
import com.bunon.model.DisputeResolution;
import com.bunon.model.SubOrder;
import com.bunon.model.User;
import com.bunon.repository.DisputeRepository;
import com.bunon.repository.SubOrderRepository;
import com.bunon.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** F20 - filing, reviewing and resolving complaints. Problems are reported with IllegalArgumentException. */
@Service
public class DisputeService {

    private final DisputeRepository disputeRepository;
    private final SubOrderRepository subOrderRepository;
    private final UserRepository userRepository;

    public DisputeService(DisputeRepository disputeRepository, SubOrderRepository subOrderRepository,
                          UserRepository userRepository) {
        this.disputeRepository = disputeRepository;
        this.subOrderRepository = subOrderRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Dispute file(String customerEmail, String category, String description, Long subOrderId) {
        if (!Dispute.CATEGORY_LABELS.containsKey(category)) {
            throw new IllegalArgumentException("Please choose what the complaint is about.");
        }
        String text = description == null ? "" : description.trim();
        if (text.length() < 20) {
            throw new IllegalArgumentException("Please describe the problem in at least 20 characters.");
        }
        if (text.length() > 1000) {
            throw new IllegalArgumentException("Please keep the description under 1000 characters.");
        }
        SubOrder subOrder = null;
        if (subOrderId != null) {
            subOrder = subOrderRepository.findById(subOrderId)
                    .orElseThrow(() -> new IllegalArgumentException("We could not find order number " + subOrderId + " in your orders."));
            if (subOrder.getOrder() == null || !subOrder.getOrder().getCustomer().getEmail().equalsIgnoreCase(customerEmail)) {
                throw new IllegalArgumentException("We could not find order number " + subOrderId + " in your orders.");
            }
        }
        User customer = userRepository.findByEmail(customerEmail).orElseThrow();
        return disputeRepository.save(new Dispute(customer, category, text, subOrder));
    }

    @Transactional
    public void startReview(Long id) {
        Dispute dispute = disputeRepository.findById(id).orElseThrow();
        if (!Dispute.OPEN.equals(dispute.getStatus())) {
            throw new IllegalArgumentException("Only open complaints can be moved to review.");
        }
        dispute.setStatus(Dispute.UNDER_REVIEW);
        disputeRepository.save(dispute);
    }

    @Transactional
    public void resolve(Long id, String decision, String notes, String adminEmail) {
        Dispute dispute = disputeRepository.findById(id).orElseThrow();
        if (Dispute.RESOLVED.equals(dispute.getStatus())) {
            throw new IllegalArgumentException("This complaint is already resolved.");
        }
        if (!DisputeResolution.DECISION_LABELS.containsKey(decision)) {
            throw new IllegalArgumentException("Please choose a decision.");
        }
        String text = notes == null ? "" : notes.trim();
        if (text.length() < 10) {
            throw new IllegalArgumentException("Please explain the decision to the customer (at least 10 characters).");
        }
        User admin = userRepository.findByEmail(adminEmail).orElseThrow();
        dispute.setResolution(new DisputeResolution(dispute, decision, text, admin));
        dispute.setStatus(Dispute.RESOLVED);
        disputeRepository.save(dispute);      // the resolution is saved together with the dispute (cascade)
    }
}