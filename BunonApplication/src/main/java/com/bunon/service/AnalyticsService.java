package com.bunon.service;

import com.bunon.model.*;
import com.bunon.repository.AnalyticsReportRepository;
import com.bunon.repository.IncomeBaselineRepository;
import com.bunon.repository.SubOrderRepository;
import com.bunon.repository.UserRepository;
import com.bunon.repository.WeaverRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * F19 - Weaver Income Impact Analyzer.
 * For every finished customer order it compares
 *   what the weaver received through Bunon  = the weaver's share (items minus Bunon's commission)
 *   what a middleman would have paid        = items total x (1 - middleman margin)
 * The margin is a baseline the administrator sets per region. Orders are grouped by the date they were placed.
 */
@Service
public class AnalyticsService {

    public static final double DEFAULT_MARGIN = 30.0;
    public static final double MIN_MARGIN = 5.0;
    public static final double MAX_MARGIN = 80.0;
    public static final int MAX_MONTHS = 24;

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    // ---- result types shown on the page ----
    public record Totals(int orders, double sales, double bunon, double middleman, double gain, double gainPercent) { }
    public record RegionRow(String district, double margin, int orders, double sales, double bunon,
                            double middleman, double gain, double gainPercent) { }
    public record WeaverRow(Weaver weaver, int orders, double sales, double bunon, double middleman,
                            double gain, double gainPercent) { }
    public record MonthRow(String label, int orders, double sales, int percentOfPeak, boolean peak) { }
    public record ProductRow(String title, int quantity, double revenue, int percentOfTop) { }
    public record Analysis(LocalDate from, LocalDate to, Totals totals, List<RegionRow> regions,
                           List<WeaverRow> weavers, List<MonthRow> months, List<ProductRow> products,
                           String peakMonth, String topProduct) { }

    /** Running totals while we loop over orders. */
    private static class Acc {
        int orders;
        double sales, bunon, middleman;
        void add(SubOrder sub, double middlemanPay) {
            orders++;
            sales += sub.getSubtotal();
            bunon += sub.getWeaverShare();
            middleman += middlemanPay;
        }
    }

    private final SubOrderRepository subOrderRepository;
    private final IncomeBaselineRepository baselineRepository;
    private final AnalyticsReportRepository reportRepository;
    private final WeaverRepository weaverRepository;
    private final UserRepository userRepository;

    public AnalyticsService(SubOrderRepository subOrderRepository, IncomeBaselineRepository baselineRepository,
                            AnalyticsReportRepository reportRepository, WeaverRepository weaverRepository,
                            UserRepository userRepository) {
        this.subOrderRepository = subOrderRepository;
        this.baselineRepository = baselineRepository;
        this.reportRepository = reportRepository;
        this.weaverRepository = weaverRepository;
        this.userRepository = userRepository;
    }

    // ---------------- The analysis ----------------

    public LocalDate defaultFrom() {
        return LocalDate.now().minusMonths(11).withDayOfMonth(1);
    }

    public Analysis analyze(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("Please choose both dates.");
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("The start date must be before the end date.");
        }
        if (YearMonth.from(from).plusMonths(MAX_MONTHS).compareTo(YearMonth.from(to)) <= 0) {
            throw new IllegalArgumentException("Please choose a period of at most " + MAX_MONTHS + " months.");
        }

        Map<String, Double> margins = marginTable();
        Map<String, Acc> byRegion = new TreeMap<>();
        Map<Long, Acc> byWeaver = new LinkedHashMap<>();
        Map<Long, Weaver> weaverById = new LinkedHashMap<>();
        Map<YearMonth, Acc> byMonth = new TreeMap<>();
        Map<String, double[]> byProduct = new HashMap<>();   // title -> {quantity, revenue}
        Acc all = new Acc();

        for (SubOrder sub : subOrderRepository.findByStatusAndOrderIsNotNull(SubOrder.COMPLETED)) {
            if (sub.getOrder().getPlacedOn() == null || sub.getWeaver() == null) {
                continue;
            }
            LocalDate placed = sub.getOrder().getPlacedOn().toLocalDate();
            if (placed.isBefore(from) || placed.isAfter(to)) {
                continue;
            }
            String district = sub.getWeaver().getDistrict() == null ? "Unknown" : sub.getWeaver().getDistrict();
            double margin = marginFor(district, margins);
            double middlemanPay = sub.getSubtotal() * (1 - margin / 100.0);

            all.add(sub, middlemanPay);
            byRegion.computeIfAbsent(district, k -> new Acc()).add(sub, middlemanPay);
            byWeaver.computeIfAbsent(sub.getWeaver().getId(), k -> new Acc()).add(sub, middlemanPay);
            weaverById.put(sub.getWeaver().getId(), sub.getWeaver());
            byMonth.computeIfAbsent(YearMonth.from(placed), k -> new Acc()).add(sub, middlemanPay);
            for (OrderItem item : sub.getItems()) {
                double[] row = byProduct.computeIfAbsent(item.getTitle(), k -> new double[2]);
                row[0] += item.getQuantity();
                row[1] += item.getLineTotal();
            }
        }

        List<RegionRow> regions = new ArrayList<>();
        for (Map.Entry<String, Acc> e : byRegion.entrySet()) {
            Acc a = e.getValue();
            double gain = a.bunon - a.middleman;
            regions.add(new RegionRow(e.getKey(), marginFor(e.getKey(), margins), a.orders, Fmt.round2(a.sales),
                    Fmt.round2(a.bunon), Fmt.round2(a.middleman), Fmt.round2(gain), percent(gain, a.middleman)));
        }

        List<WeaverRow> weavers = new ArrayList<>();
        for (Map.Entry<Long, Acc> e : byWeaver.entrySet()) {
            Acc a = e.getValue();
            double gain = a.bunon - a.middleman;
            weavers.add(new WeaverRow(weaverById.get(e.getKey()), a.orders, Fmt.round2(a.sales),
                    Fmt.round2(a.bunon), Fmt.round2(a.middleman), Fmt.round2(gain), percent(gain, a.middleman)));
        }
        weavers.sort(Comparator.comparingDouble(WeaverRow::gain).reversed());

        // Seasonal demand: every month in the period, even months with no sales
        double peakSales = 0;
        YearMonth peakMonth = null;
        for (Map.Entry<YearMonth, Acc> e : byMonth.entrySet()) {
            if (e.getValue().sales > peakSales) {
                peakSales = e.getValue().sales;
                peakMonth = e.getKey();
            }
        }
        List<MonthRow> months = new ArrayList<>();
        for (YearMonth m = YearMonth.from(from); !m.isAfter(YearMonth.from(to)); m = m.plusMonths(1)) {
            Acc a = byMonth.get(m);
            double sales = a == null ? 0 : a.sales;
            int orders = a == null ? 0 : a.orders;
            int share = peakSales == 0 ? 0 : (int) Math.round(100 * sales / peakSales);
            months.add(new MonthRow(m.format(MONTH_FORMAT), orders, Fmt.round2(sales), share, m.equals(peakMonth)));
        }

        // Popular products: top 5 by quantity sold, then by revenue
        List<Map.Entry<String, double[]>> sorted = new ArrayList<>(byProduct.entrySet());
        sorted.sort((x, y) -> {
            int byQty = Double.compare(y.getValue()[0], x.getValue()[0]);
            return byQty != 0 ? byQty : Double.compare(y.getValue()[1], x.getValue()[1]);
        });
        List<ProductRow> products = new ArrayList<>();
        double topQty = sorted.isEmpty() ? 0 : sorted.get(0).getValue()[0];
        for (int i = 0; i < Math.min(5, sorted.size()); i++) {
            Map.Entry<String, double[]> e = sorted.get(i);
            int share = topQty == 0 ? 0 : (int) Math.round(100 * e.getValue()[0] / topQty);
            products.add(new ProductRow(e.getKey(), (int) e.getValue()[0], Fmt.round2(e.getValue()[1]), share));
        }

        double totalGain = all.bunon - all.middleman;
        Totals totals = new Totals(all.orders, Fmt.round2(all.sales), Fmt.round2(all.bunon),
                Fmt.round2(all.middleman), Fmt.round2(totalGain), percent(totalGain, all.middleman));
        return new Analysis(from, to, totals, regions, weavers, months, products,
                peakMonth == null ? "No sales yet" : peakMonth.format(MONTH_FORMAT),
                products.isEmpty() ? "No sales yet" : products.get(0).title());
    }

    // ---------------- Middleman baseline (set by the administrator) ----------------

    public List<IncomeBaseline> baselines() {
        return baselineRepository.findAllByOrderByDistrictAsc();
    }

    /** Districts where weavers work, plus "ALL" for the default value. */
    public List<String> districtChoices() {
        TreeSet<String> districts = new TreeSet<>();
        for (Weaver w : weaverRepository.findAll()) {
            if (w.getDistrict() != null && !w.getDistrict().isBlank()) {
                districts.add(w.getDistrict().trim());
            }
        }
        List<String> choices = new ArrayList<>();
        choices.add(IncomeBaseline.DEFAULT_DISTRICT);
        choices.addAll(districts);
        return choices;
    }

    @Transactional
    public void setBaseline(String district, double marginPercent, String adminEmail) {
        if (district == null || district.isBlank()) {
            throw new IllegalArgumentException("Please choose a region.");
        }
        String key = district.trim();
        String chosen = null;
        for (String option : districtChoices()) {
            if (option.equalsIgnoreCase(key)) {
                chosen = option;
            }
        }
        if (chosen == null) {
            throw new IllegalArgumentException("Please choose a region from the list.");
        }
        if (Double.isNaN(marginPercent) || marginPercent < MIN_MARGIN || marginPercent > MAX_MARGIN) {
            throw new IllegalArgumentException("The middleman share must be between "
                    + (int) MIN_MARGIN + "% and " + (int) MAX_MARGIN + "%.");
        }
        User admin = userRepository.findByEmail(adminEmail).orElseThrow();
        IncomeBaseline baseline = baselineRepository.findByDistrictIgnoreCase(chosen).orElse(null);
        if (baseline == null) {
            baseline = new IncomeBaseline(chosen, marginPercent, admin);
        } else {
            baseline.update(marginPercent, admin);
        }
        baselineRepository.save(baseline);
    }

    // ---------------- Saved reports ----------------

    public List<AnalyticsReport> reports() {
        return reportRepository.findAllByOrderByIdDesc();
    }

    @Transactional
    public AnalyticsReport saveReport(LocalDate from, LocalDate to, String notes, String adminEmail) {
        Analysis a = analyze(from, to);
        String text = notes == null ? "" : notes.trim();
        if (text.length() > 300) {
            throw new IllegalArgumentException("Please keep the note under 300 characters.");
        }
        if (a.totals().orders() == 0) {
            throw new IllegalArgumentException("There are no finished orders in this period, so there is nothing to save.");
        }
        User admin = userRepository.findByEmail(adminEmail).orElseThrow();
        Totals t = a.totals();
        return reportRepository.save(new AnalyticsReport(from, to, t.orders(), t.sales(), t.bunon(), t.middleman(),
                t.gain(), t.gainPercent(), a.peakMonth(), a.topProduct(), text, admin));
    }

    // ---------------- Helpers ----------------

    /** district (lower case) -> middleman margin percent; "all" holds the default. */
    private Map<String, Double> marginTable() {
        Map<String, Double> table = new HashMap<>();
        table.put(IncomeBaseline.DEFAULT_DISTRICT.toLowerCase(), DEFAULT_MARGIN);
        for (IncomeBaseline b : baselineRepository.findAll()) {
            table.put(b.getDistrict().toLowerCase(), b.getMiddlemanMarginPercent());
        }
        return table;
    }

    private double marginFor(String district, Map<String, Double> table) {
        Double own = table.get(district.toLowerCase());
        return own != null ? own : table.get(IncomeBaseline.DEFAULT_DISTRICT.toLowerCase());
    }

    private double percent(double part, double whole) {
        return whole <= 0 ? 0 : Fmt.round2(100.0 * part / whole);
    }
}