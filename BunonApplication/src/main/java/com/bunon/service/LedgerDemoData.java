package com.bunon.service;

import com.bunon.model.LedgerEntry;
import com.bunon.model.RevenueDistribution;
import com.bunon.model.Role;
import com.bunon.model.User;
import com.bunon.model.Weaver;
import com.bunon.repository.LedgerEntryRepository;
import com.bunon.repository.UserRepository;
import com.bunon.repository.WeaverRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Demo data for F14: two more cooperative members, one settled revenue sharing and a few open ledger entries. */
@Component
public class LedgerDemoData {

    private final LedgerEntryRepository entryRepository;
    private final UserRepository userRepository;
    private final WeaverRepository weaverRepository;
    private final PasswordEncoder passwordEncoder;
    private final LedgerService ledgerService;

    public LedgerDemoData(LedgerEntryRepository entryRepository, UserRepository userRepository,
                          WeaverRepository weaverRepository, PasswordEncoder passwordEncoder,
                          LedgerService ledgerService) {
        this.entryRepository = entryRepository;
        this.userRepository = userRepository;
        this.weaverRepository = weaverRepository;
        this.passwordEncoder = passwordEncoder;
        this.ledgerService = ledgerService;
    }

    public void seed() {
        if (entryRepository.count() > 0) {
            return;
        }
        Weaver karim = weaverRepository.findByUserEmail("coop@bunon.test").orElse(null);
        if (karim == null) {
            return;
        }
        Weaver salma = member("Salma Akter", "salma@bunon.test", "01700000010", "salma", "Pabna", "Silk and tant sarees");
        Weaver jabbar = member("Jabbar Hossain", "jabbar@bunon.test", "01700000011", "jabbar", "Tangail", "Cotton gamchha");

        LocalDate today = LocalDate.now();
        add(LedgerEntry.CONTRIBUTION, "Membership fee", "Starting capital", "5000", today.minusDays(70), karim, karim);
        add(LedgerEntry.CONTRIBUTION, "Membership fee", "Starting capital", "3000", today.minusDays(69), salma, karim);
        add(LedgerEntry.CONTRIBUTION, "Membership fee", "Starting capital", "2000", today.minusDays(68), jabbar, karim);
        add(LedgerEntry.INCOME, "Product sales", "Eid collection sales", "24000", today.minusDays(55), null, karim);
        add(LedgerEntry.INCOME, "Bulk order", "Boutique order from Dhaka", "18500", today.minusDays(48), null, salma);
        add(LedgerEntry.EXPENSE, "Raw materials", "Cotton and silk yarn", "12000", today.minusDays(52), null, karim);
        add(LedgerEntry.EXPENSE, "Transport", "Delivery to Dhaka", "1800", today.minusDays(47), null, jabbar);
        ledgerService.distribute(10, RevenueDistribution.BY_CONTRIBUTION, "Share-out for the first two months", karim);

        add(LedgerEntry.INCOME, "Product sales", "Saree and lungi sales", "14500", today.minusDays(12), null, karim);
        add(LedgerEntry.INCOME, "Bulk order", "School uniform fabric", "6200", today.minusDays(6), null, jabbar);
        add(LedgerEntry.EXPENSE, "Group buy payment", "Cotton yarn group buy", "3400", today.minusDays(9), null, salma);
        add(LedgerEntry.EXPENSE, "Transport", "Courier charges", "900", today.minusDays(4), null, karim);
        add(LedgerEntry.CONTRIBUTION, "Membership fee", "Extra capital", "1500", today.minusDays(3), jabbar, jabbar);
    }

    private Weaver member(String name, String email, String phone, String username, String district, String craft) {
        User user = userRepository.findByEmail(email).orElseGet(() -> {
            User created = new User(name, email, phone, passwordEncoder.encode("bunon123"), Role.COOPERATIVE_MEMBER);
            if (!userRepository.existsByUsername(username)) {
                created.setUsername(username);
            }
            return userRepository.save(created);
        });
        return weaverRepository.findByUserEmail(email)
                .orElseGet(() -> weaverRepository.save(new Weaver(name, district, craft, "Cooperative member.", user)));
    }

    private void add(String type, String category, String note, String amount, LocalDate date, Weaver member, Weaver by) {
        ledgerService.record(type, category, note, new BigDecimal(amount), date, member == null ? null : member.getId(), by);
    }
}
