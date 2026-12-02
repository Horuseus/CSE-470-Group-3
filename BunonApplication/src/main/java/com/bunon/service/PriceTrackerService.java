package com.bunon.service;

import com.bunon.model.Fmt;
import com.bunon.model.GroupBuyRequest;
import com.bunon.model.Material;
import com.bunon.model.MaterialPrice;
import com.bunon.model.Weaver;
import com.bunon.repository.GroupBuyRequestRepository;
import com.bunon.repository.MaterialPriceRepository;
import com.bunon.repository.MaterialRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * F13 - material prices, price trends and the "start a group buy" suggestion that feeds F11.
 * Problems are reported with IllegalArgumentException(message); controllers show the message.
 */
@Service
public class PriceTrackerService {

    public static final double DROP_PERCENT = 5.0;     // this far below the recent average counts as a drop
    public static final int RECENT_DAYS = 30;          // ...if the new price was recorded within this many days
    private static final int AVERAGE_OF = 5;           // the recent average uses up to 5 earlier prices
    private static final double MAX_PRICE = 1_000_000;

    /** What the tracker knows about one material. */
    public record Trend(Material material, MaterialPrice latest, MaterialPrice previous, double average,
                        double lowest, double highest, double changePercent, boolean drop, int records) {

        public String changeLabel() {
            return records < 2 ? "-" : String.format(Locale.ROOT, "%+.1f%%", changePercent);
        }

        public String averageLabel() { return Fmt.taka(average); }
        public String lowestLabel() { return Fmt.taka(lowest); }
        public String highestLabel() { return Fmt.taka(highest); }

        public String state() {
            if (latest == null) return "NONE";
            if (records < 2) return "NEW";
            if (drop) return "DROP";
            if (changePercent <= -DROP_PERCENT) return "LOWER";
            if (changePercent >= DROP_PERCENT) return "UP";
            return "STEADY";
        }

        public String stateLabel() {
            return switch (state()) {
                case "NONE" -> "No prices yet";
                case "NEW" -> "First price";
                case "DROP" -> "Price drop";
                case "LOWER" -> "Lower";
                case "UP" -> "Price up";
                default -> "Steady";
            };
        }
    }

    private final MaterialRepository materialRepository;
    private final MaterialPriceRepository priceRepository;
    private final GroupBuyRequestRepository requestRepository;

    public PriceTrackerService(MaterialRepository materialRepository, MaterialPriceRepository priceRepository,
                               GroupBuyRequestRepository requestRepository) {
        this.materialRepository = materialRepository;
        this.priceRepository = priceRepository;
        this.requestRepository = requestRepository;
    }

    public Trend trendFor(Material material) {
        List<MaterialPrice> history = priceRepository.findByMaterialIdOrderByRecordedOnDescIdDesc(material.getId());
        if (history.isEmpty()) {
            return new Trend(material, null, null, 0, 0, 0, 0, false, 0);
        }
        MaterialPrice latest = history.get(0);
        double lowest = latest.getPricePerUnit();
        double highest = lowest;
        for (MaterialPrice p : history) {
            lowest = Math.min(lowest, p.getPricePerUnit());
            highest = Math.max(highest, p.getPricePerUnit());
        }
        if (history.size() < 2) {
            return new Trend(material, latest, null, latest.getPricePerUnit(), lowest, highest, 0, false, 1);
        }

        List<MaterialPrice> earlier = history.subList(1, Math.min(history.size(), 1 + AVERAGE_OF));
        double sum = 0;
        for (MaterialPrice p : earlier) {
            sum += p.getPricePerUnit();
        }
        double average = sum / earlier.size();
        double change = average > 0 ? (latest.getPricePerUnit() - average) / average * 100 : 0;
        boolean recent = !latest.getRecordedOn().isBefore(LocalDate.now().minusDays(RECENT_DAYS));
        boolean drop = recent && change <= -DROP_PERCENT;
        return new Trend(material, latest, history.get(1), average, lowest, highest, change, drop, history.size());
    }

    public List<Trend> trends() {
        List<Trend> list = new ArrayList<>();
        for (Material material : materialRepository.findAllByOrderByNameAsc()) {
            list.add(trendFor(material));
        }
        return list;
    }

    public boolean hasActiveGroupBuy(Long materialId) {
        return requestRepository.existsByMaterialIdAndStatusAndDeadlineGreaterThanEqual(
                materialId, GroupBuyRequest.OPEN, LocalDate.now());
    }

    /** True when the price just dropped and nobody has an open group buy for this material yet. */
    public boolean suggestsGroupBuy(Trend trend) {
        return trend.drop() && !hasActiveGroupBuy(trend.material().getId());
    }

    /** Materials whose price dropped recently (F13). */
    public List<Trend> drops() {
        return trends().stream().filter(Trend::drop).toList();
    }

    /** The drops that have no open group buy yet: these are shown as suggestions on the group-buy page (F11). */
    public List<Trend> suggestions() {
        return drops().stream().filter(this::suggestsGroupBuy).toList();
    }

    @Transactional
    public Material addMaterial(String name, String category, String unit) {
        String cleanName = name == null ? "" : name.trim();
        String cleanUnit = unit == null ? "" : unit.trim();
        if (cleanName.isEmpty() || cleanName.length() > 60) {
            throw new IllegalArgumentException("Please enter a material name (up to 60 characters).");
        }
        if (!Material.CATEGORY_LABELS.containsKey(category)) {
            throw new IllegalArgumentException("Please choose a material type.");
        }
        if (cleanUnit.isEmpty() || cleanUnit.length() > 20) {
            throw new IllegalArgumentException("Please enter the unit, for example kg or litre.");
        }
        if (materialRepository.existsByNameIgnoreCase(cleanName)) {
            throw new IllegalArgumentException("\"" + cleanName + "\" is already in the list.");
        }
        return materialRepository.save(new Material(cleanName, category, cleanUnit));
    }

    @Transactional
    public MaterialPrice recordPrice(Weaver by, Long materialId, double pricePerUnit, String supplier, LocalDate date) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new IllegalArgumentException("Please choose a material."));
        if (!(pricePerUnit > 0 && pricePerUnit <= MAX_PRICE)) {
            throw new IllegalArgumentException("The price must be more than 0 and not above 1,000,000.");
        }
        LocalDate day = date == null ? LocalDate.now() : date;
        if (day.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("The date cannot be in the future.");
        }
        String cleanSupplier = supplier == null ? "" : supplier.trim();
        if (cleanSupplier.length() > 80) {
            throw new IllegalArgumentException("Please keep the supplier name under 80 characters.");
        }
        return priceRepository.save(new MaterialPrice(material, pricePerUnit, cleanSupplier, day, by));
    }

    /** Removes a price the member recorded themselves. Returns the material id so the page can reopen it. */
    @Transactional
    public Long deletePrice(Weaver by, Long priceId) {
        MaterialPrice price = priceRepository.findById(priceId)
                .orElseThrow(() -> new IllegalArgumentException("We could not find this price."));
        if (price.getRecordedBy() == null || !price.getRecordedBy().getId().equals(by.getId())) {
            throw new AccessDeniedException("You can only remove prices you recorded.");
        }
        Long materialId = price.getMaterial().getId();
        priceRepository.delete(price);
        return materialId;
    }
}
