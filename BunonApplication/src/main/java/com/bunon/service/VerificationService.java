package com.bunon.service;

import com.bunon.model.User;
import com.bunon.model.VerificationApplication;
import com.bunon.model.Weaver;
import com.bunon.repository.UserRepository;
import com.bunon.repository.VerificationApplicationRepository;
import com.bunon.repository.WeaverRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** F16 - weaver NID submission and the administrator's decision. Problems are reported with IllegalArgumentException. */
@Service
public class VerificationService {

    public static final String VERIFIED = "VERIFIED";

    private final VerificationApplicationRepository applicationRepository;
    private final WeaverRepository weaverRepository;
    private final UserRepository userRepository;
    private final FileStorageService storage;

    public VerificationService(VerificationApplicationRepository applicationRepository, WeaverRepository weaverRepository,
                               UserRepository userRepository, FileStorageService storage) {
        this.applicationRepository = applicationRepository;
        this.weaverRepository = weaverRepository;
        this.userRepository = userRepository;
        this.storage = storage;
    }

    /** Checks the NID number and photo WITHOUT saving anything (sign-up calls this before creating the account). */
    public String validateSubmission(String nidNumber, MultipartFile nidImage) {
        String nid = nidNumber == null ? "" : nidNumber.replaceAll("[\\s-]", "");
        if (!nid.matches("\\d{10}|\\d{13}|\\d{17}")) {
            throw new IllegalArgumentException("Please enter a valid NID number (10, 13 or 17 digits).");
        }
        if (nidImage == null || nidImage.isEmpty()) {
            throw new IllegalArgumentException("Please upload a clear photo of your NID card.");
        }
        String name = nidImage.getOriginalFilename() == null ? "" : nidImage.getOriginalFilename().toLowerCase();
        if (!name.matches(".*\\.(jpg|jpeg|png|gif)")) {
            throw new IllegalArgumentException("Please upload a JPG, PNG or GIF picture.");
        }
        if (applicationRepository.existsByNidNumberAndStatus(nid, VerificationApplication.APPROVED)) {
            throw new IllegalArgumentException("This NID number is already registered to a verified weaver.");
        }
        return nid;
    }

    /** A weaver may send a new application only when nothing is waiting and they are not verified yet. */
    public boolean canSubmit(Weaver weaver) {
        String status = weaver.getVerificationStatus();
        return !"PENDING".equals(status) && !VERIFIED.equals(status);
    }

    @Transactional
    public VerificationApplication submit(Weaver weaver, String nidNumber, MultipartFile nidImage) {
        if (!canSubmit(weaver)) {
            throw new IllegalArgumentException("You cannot send a new application right now.");
        }
        String nid = validateSubmission(nidNumber, nidImage);
        String fileName;
        try {
            fileName = storage.savePrivate(nidImage);
        } catch (IOException e) {
            throw new IllegalArgumentException(e.getMessage());
        }
        weaver.setVerificationStatus("PENDING");
        weaverRepository.save(weaver);
        return applicationRepository.save(new VerificationApplication(weaver, nid, fileName));
    }

    /** action = APPROVE, REJECT or CORRECTION. Rejecting or asking for a correction needs a note for the weaver. */
    @Transactional
    public void decide(Long applicationId, String action, String note, String adminEmail) {
        VerificationApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found."));
        if (!VerificationApplication.PENDING.equals(app.getStatus())) {
            throw new IllegalArgumentException("This application was already reviewed.");
        }
        User admin = userRepository.findByEmail(adminEmail).orElseThrow();
        String cleanNote = note == null ? "" : note.trim();
        Weaver weaver = app.getWeaver();

        switch (action) {
            case "APPROVE" -> {
                app.approve(admin, cleanNote);
                weaver.setVerificationStatus(VERIFIED);
            }
            case "REJECT" -> {
                requireNote(cleanNote);
                app.reject(admin, cleanNote);
                weaver.setVerificationStatus("REJECTED");
            }
            case "CORRECTION" -> {
                requireNote(cleanNote);
                app.requestCorrection(admin, cleanNote);
                weaver.setVerificationStatus("CORRECTION_REQUESTED");
            }
            default -> throw new IllegalArgumentException("Unknown decision.");
        }
        weaverRepository.save(weaver);
        applicationRepository.save(app);
    }

    private void requireNote(String note) {
        if (note.length() < 5) {
            throw new IllegalArgumentException("Please write a short note so the weaver knows why.");
        }
    }
}