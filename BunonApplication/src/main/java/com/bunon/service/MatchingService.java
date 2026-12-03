package com.bunon.service;

import com.bunon.model.CustomRequest;
import com.bunon.model.Loom;
import com.bunon.model.Weaver;
import com.bunon.repository.LoomRepository;
import com.bunon.repository.WeaverRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * F6: which weavers suit a custom request?
 * Score: style match 40 + same region 30 + can finish by the required date 30.
 * A weaver needs a style or region match and at least one active loom to be listed.
 */
@Service
public class MatchingService {

    public static final int HOURS_PER_PIECE = 16;
    private static final Set<String> SKIP_WORDS = Set.of("and", "the", "with", "for");

    public record Match(Weaver weaver, int score, boolean styleMatch, boolean regionMatch,
                        boolean canMeetDeadline, LocalDate earliest) { }

    private final WeaverRepository weaverRepository;
    private final LoomRepository loomRepository;
    private final LoomScheduleService scheduleService;

    public MatchingService(WeaverRepository weaverRepository, LoomRepository loomRepository,
                           LoomScheduleService scheduleService) {
        this.weaverRepository = weaverRepository;
        this.loomRepository = loomRepository;
        this.scheduleService = scheduleService;
    }

    public List<Match> matchesFor(CustomRequest request) {
        List<Match> result = new ArrayList<>();
        for (Weaver weaver : weaverRepository.findAll()) {
            Match match = evaluate(request, weaver);
            if (match != null) {
                result.add(match);
            }
        }
        result.sort((a, b) -> {
            if (a.score() != b.score()) return Integer.compare(b.score(), a.score());
            if (a.earliest() == null) return b.earliest() == null ? 0 : 1;
            if (b.earliest() == null) return -1;
            return a.earliest().compareTo(b.earliest());
        });
        return result;
    }

    /** Returns null when this weaver does not suit the request. */
    public Match evaluate(CustomRequest request, Weaver weaver) {
        if (weaver.getUser() == null) {
            return null;
        }
        List<Loom> active = new ArrayList<>();
        for (Loom loom : loomRepository.findByWeaverId(weaver.getId())) {
            if ("ACTIVE".equals(loom.getStatus()) && loom.getWeeklyHours() > 0) {
                active.add(loom);
            }
        }
        if (active.isEmpty()) {
            return null;
        }

        String specialization = weaver.getSpecialization() == null ? "" : weaver.getSpecialization().toLowerCase();
        boolean style = mentions(specialization, request.getCategory()) || mentions(specialization, request.getWeaveType());
        String district = weaver.getDistrict() == null ? "" : weaver.getDistrict().trim();
        boolean region = request.getRegion() != null && !request.getRegion().isBlank()
                && request.getRegion().trim().equalsIgnoreCase(district);
        if (!style && !region) {
            return null;
        }

        int hours = request.getQuantity() * HOURS_PER_PIECE;
        LocalDate earliest = null;
        for (Loom loom : active) {
            LocalDate date = scheduleService.earliestCompletion(loom, hours);
            if (date != null && (earliest == null || date.isBefore(earliest))) {
                earliest = date;
            }
        }
        boolean meets = earliest != null && request.getRequiredBy() != null && !earliest.isAfter(request.getRequiredBy());
        int score = (style ? 40 : 0) + (region ? 30 : 0) + (meets ? 30 : 0);
        return new Match(weaver, score, style, region, meets, earliest);
    }

    private boolean mentions(String text, String phrase) {
        if (phrase == null) {
            return false;
        }
        for (String word : phrase.toLowerCase().split("\\P{L}+")) {
            if (word.length() >= 3 && !SKIP_WORDS.contains(word) && text.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
