package com.bunon.service;

import com.bunon.model.User;
import com.bunon.model.VerificationApplication;
import com.bunon.repository.UserRepository;
import com.bunon.repository.VerificationApplicationRepository;
import com.bunon.repository.WeaverRepository;
import org.springframework.stereotype.Component;

/** Demo data for F16: the seeded weaver is already verified, the seeded cooperative member is waiting in the queue. */
@Component
public class VerificationDemoData {

    private final VerificationApplicationRepository applicationRepository;
    private final WeaverRepository weaverRepository;
    private final UserRepository userRepository;

    public VerificationDemoData(VerificationApplicationRepository applicationRepository,
                                WeaverRepository weaverRepository, UserRepository userRepository) {
        this.applicationRepository = applicationRepository;
        this.weaverRepository = weaverRepository;
        this.userRepository = userRepository;
    }

    public void seed() {
        if (applicationRepository.count() > 0) {
            return;
        }
        User admin = userRepository.findByEmail("admin@bunon.test").orElse(null);

        weaverRepository.findByUserEmail("weaver@bunon.test").ifPresent(weaver -> {
            VerificationApplication app = new VerificationApplication(weaver, "1990123456789", null);
            app.approve(admin, "Demo data: NID checked.");
            weaver.setVerificationStatus("VERIFIED");
            weaverRepository.save(weaver);
            applicationRepository.save(app);
        });

        weaverRepository.findByUserEmail("coop@bunon.test").ifPresent(weaver -> {
            weaver.setVerificationStatus("PENDING");
            weaverRepository.save(weaver);
            applicationRepository.save(new VerificationApplication(weaver, "1985987654321", null));
        });
    }
}