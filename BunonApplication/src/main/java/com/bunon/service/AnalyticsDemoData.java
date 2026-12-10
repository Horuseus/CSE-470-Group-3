package com.bunon.service;

import com.bunon.model.*;
import com.bunon.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Demo data for F18 and F19 (demo data only, switched off with bunon.seed-analytics-demo=false).
 * Adds a year of finished customer orders so the income impact dashboard has something to show, parcels that
 * give the couriers a delivery history, one parcel that is already late (to show a delay alert) and one finished
 * order that is still waiting for a courier. Also sets the default middleman baseline.
 */
@Component
public class AnalyticsDemoData {

    private static final String DEMO_NOTE = "Demo history (F18/F19)";
    private static final String CUSTOMER_ADDRESS = "House 12, Road 4, Dhanmondi, Dhaka";

    // R = Rahima (Tangail), K = Karim (Sirajganj)
    // daysAgo, weaver, product title, unit price, quantity, courier (null = not sent yet), on time?, delivered? (false = still travelling)
    private static final Object[][] ORDERS = {
            {330, "R", "Jamdani Saree, Peacock Border", 8500.0, 1, "Sundarban Courier Service", true, true},
            {300, "K", "Khadi Lungi", 950.0, 4, "SA Paribahan", true, true},
            {270, "R", "Nakshi Kantha Throw", 3200.0, 2, "Sundarban Courier Service", true, true},
            {240, "R", "Rajshahi Silk Scarf", 1800.0, 3, "SA Paribahan", false, true},
            {180, "K", "Khadi Lungi", 950.0, 6, "Sundarban Courier Service", true, true},
            {150, "R", "Jamdani Saree, Peacock Border", 8500.0, 2, "Sundarban Courier Service", true, true},
            {120, "R", "Indigo Khadi Panjabi", 2400.0, 2, "SA Paribahan", true, true},
            {90, "K", "Khadi Gamcha", 350.0, 10, "RedX", false, true},
            {60, "R", "Jamdani Saree, Peacock Border", 8500.0, 3, "Sundarban Courier Service", false, true},
            {30, "R", "Nakshi Kantha Throw", 3200.0, 1, "RedX", true, true},
            {14, "R", "Rajshahi Silk Scarf", 1800.0, 2, "SA Paribahan", true, false},   // sent, now overdue -> late alert
            {3, "K", "Khadi Lungi", 950.0, 3, null, true, false}                         // finished, waiting for a courier
    };

    private final boolean enabled;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final WeaverRepository weaverRepository;
    private final ProductRepository productRepository;
    private final CourierRepository courierRepository;
    private final ShipmentRepository shipmentRepository;
    private final IncomeBaselineRepository baselineRepository;

    public AnalyticsDemoData(@Value("${bunon.seed-analytics-demo:true}") boolean enabled,
                             OrderRepository orderRepository, UserRepository userRepository,
                             WeaverRepository weaverRepository, ProductRepository productRepository,
                             CourierRepository courierRepository, ShipmentRepository shipmentRepository,
                             IncomeBaselineRepository baselineRepository) {
        this.enabled = enabled;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.weaverRepository = weaverRepository;
        this.productRepository = productRepository;
        this.courierRepository = courierRepository;
        this.shipmentRepository = shipmentRepository;
        this.baselineRepository = baselineRepository;
    }

    @Transactional
    public void seed() {
        if (!enabled) {
            return;
        }
        User admin = userRepository.findByEmail("admin@bunon.test").orElse(null);
        if (admin == null) {
            return;
        }
        if (baselineRepository.count() == 0) {
            baselineRepository.save(new IncomeBaseline(IncomeBaseline.DEFAULT_DISTRICT,
                    AnalyticsService.DEFAULT_MARGIN, admin));
        }

        User customer = userRepository.findByEmail("customer@bunon.test").orElse(null);
        Weaver rahima = weaverRepository.findByUserEmail("weaver@bunon.test").orElse(null);
        Weaver karim = weaverRepository.findByUserEmail("coop@bunon.test").orElse(null);
        if (customer == null || rahima == null || karim == null) {
            return;
        }
        boolean alreadySeeded = orderRepository.findAll().stream().anyMatch(o -> DEMO_NOTE.equals(o.getNote()));
        if (alreadySeeded) {
            return;
        }

        int tracking = 100200;
        for (Object[] row : ORDERS) {
            int daysAgo = (Integer) row[0];
            Weaver weaver = "R".equals(row[1]) ? rahima : karim;
            String title = (String) row[2];
            double price = (Double) row[3];
            int quantity = (Integer) row[4];
            String courierName = (String) row[5];
            boolean onTime = (Boolean) row[6];
            boolean delivered = (Boolean) row[7];

            LocalDate placed = LocalDate.now().minusDays(daysAgo);
            Order order = new Order(customer, CUSTOMER_ADDRESS, DEMO_NOTE);
            order.setPlacedOn(LocalDateTime.of(placed, LocalTime.NOON));

            SubOrder sub = new SubOrder(order, weaver, title);
            double subtotal = price * quantity;
            sub.setSubtotal(subtotal);
            sub.setCommission(subtotal * CheckoutService.COMMISSION_RATE);
            sub.setWeaverShare(subtotal - sub.getCommission());
            sub.setShippingFee(CheckoutService.PARCEL_FEE);

            Product product = productRepository.findByWeaverId(weaver.getId()).stream()
                    .filter(p -> p.getTitle().equals(title)).findFirst().orElse(null);
            sub.getItems().add(new OrderItem(sub, product, title, quantity, price, false));

            sub.createMilestones();
            for (Milestone m : sub.getMilestones()) {
                m.update(Milestone.COMPLETED, null);
            }
            sub.setStatus(SubOrder.COMPLETED);
            sub.setDone(true);

            order.getSubOrders().add(sub);
            order.setTotals(subtotal, CheckoutService.PARCEL_FEE);
            order = orderRepository.save(order);
            sub = order.getSubOrders().get(0);

            if (courierName != null) {
                Courier courier = courierRepository.findAll().stream()
                        .filter(c -> c.getName().equals(courierName)).findFirst().orElse(null);
                if (courier != null) {
                    LocalDate sent = placed.plusDays(8);
                    LocalDate expected = sent.plusDays(courier.getStandardDays());
                    Shipment s = new Shipment(sub, courier, "DEMO-" + (tracking++), sent, expected,
                            Shipment.LOW, "Demo parcel.", admin);
                    if (delivered) {
                        s.setStatus(Shipment.DELIVERED);
                        s.setDeliveredOn(onTime ? expected : expected.plusDays(2));
                    } else {
                        s.setStatus(Shipment.IN_TRANSIT);
                    }
                    shipmentRepository.save(s);
                }
            }
        }
    }
}