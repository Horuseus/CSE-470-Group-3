package com.bunon.service;

import com.bunon.model.CraftSeal;
import com.bunon.model.Product;
import com.bunon.model.Weaver;
import com.bunon.repository.CraftSealRepository;
import com.bunon.repository.ProductRepository;
import com.bunon.repository.UserRepository;
import com.bunon.repository.WeaverRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** F17 - rules for giving and taking back the Authentic Handloom Craft Seal. */
@Service
public class SealService {

    private final CraftSealRepository sealRepository;
    private final WeaverRepository weaverRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public SealService(CraftSealRepository sealRepository, WeaverRepository weaverRepository,
                       ProductRepository productRepository, UserRepository userRepository) {
        this.sealRepository = sealRepository;
        this.weaverRepository = weaverRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CraftSeal assignToWeaver(Long weaverId, String level, String evidence, String adminEmail) {
        Weaver weaver = weaverRepository.findById(weaverId)
                .orElseThrow(() -> new IllegalArgumentException("Weaver not found."));
        checkInput(level, evidence);
        requireVerified(weaver);
        if (sealRepository.findFirstByWeaverIdAndProductIsNullAndStatus(weaverId, "ACTIVE").isPresent()) {
            throw new IllegalArgumentException("This weaver already has an active seal. Revoke it first to change the level.");
        }
        return save(new CraftSeal(level, evidence.trim(), LocalDate.now(), weaver, null), adminEmail);
    }

    @Transactional
    public CraftSeal assignToProduct(Long productId, String level, String evidence, String adminEmail) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found."));
        checkInput(level, evidence);
        requireVerified(product.getWeaver());
        if (sealRepository.findFirstByProductIdAndStatus(productId, "ACTIVE").isPresent()) {
            throw new IllegalArgumentException("This product already has an active seal.");
        }
        return save(new CraftSeal(level, evidence.trim(), LocalDate.now(), product.getWeaver(), product), adminEmail);
    }

    @Transactional
    public void revoke(Long sealId, String reason) {
        CraftSeal seal = sealRepository.findById(sealId)
                .orElseThrow(() -> new IllegalArgumentException("Seal not found."));
        if (!seal.isActive()) {
            throw new IllegalArgumentException("This seal is already revoked.");
        }
        if (reason == null || reason.trim().length() < 5) {
            throw new IllegalArgumentException("Please write the reason for revoking the seal.");
        }
        seal.revoke(reason.trim());
        sealRepository.save(seal);
    }

    private void checkInput(String level, String evidence) {
        if (!CraftSeal.LEVELS.contains(level)) {
            throw new IllegalArgumentException("Please choose a seal level.");
        }
        if (evidence == null || evidence.trim().length() < 10) {
            throw new IllegalArgumentException("Please describe the evidence you checked (at least 10 characters).");
        }
    }

    private void requireVerified(Weaver weaver) {
        if (weaver == null || !weaver.isVerified()) {
            throw new IllegalArgumentException("Only verified weavers (and their products) can receive a seal.");
        }
    }

    private CraftSeal save(CraftSeal seal, String adminEmail) {
        seal.setIssuedBy(userRepository.findByEmail(adminEmail).orElse(null));
        return sealRepository.save(seal);
    }
}