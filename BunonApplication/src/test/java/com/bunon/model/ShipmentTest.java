package com.bunon.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** F18 - the delay alert rules on a Shipment. */
class ShipmentTest {

    private final LocalDate today = LocalDate.of(2026, 12, 9);

    private Shipment parcelDueOn(LocalDate expected) {
        return new Shipment(null, null, "SB-10001", expected.minusDays(3), expected, Shipment.LOW, "", null);
    }

    @Test
    void parcelPastItsExpectedDateIsLate() {
        Shipment s = parcelDueOn(today.minusDays(2));
        assertEquals("LATE", s.alertLevel(today));
        assertEquals(2, s.daysLate(today));
    }

    @Test
    void parcelDueTodayOrTomorrowIsDueSoon() {
        assertEquals("DUE_SOON", parcelDueOn(today).alertLevel(today));
        assertEquals("DUE_SOON", parcelDueOn(today.plusDays(1)).alertLevel(today));
    }

    @Test
    void parcelDueLaterHasNoAlert() {
        assertEquals("NONE", parcelDueOn(today.plusDays(3)).alertLevel(today));
    }

    @Test
    void deliveredParcelNeverAlerts() {
        Shipment s = parcelDueOn(today.minusDays(5));
        s.setStatus(Shipment.DELIVERED);
        s.setDeliveredOn(today.minusDays(4));
        assertEquals("NONE", s.alertLevel(today));
        assertEquals(0, s.daysLate(today));
    }

    @Test
    void onTimeMeansDeliveredOnOrBeforeTheExpectedDate() {
        Shipment early = parcelDueOn(today);
        early.setStatus(Shipment.DELIVERED);
        early.setDeliveredOn(today);
        assertTrue(early.wasOnTime());

        Shipment late = parcelDueOn(today);
        late.setStatus(Shipment.DELIVERED);
        late.setDeliveredOn(today.plusDays(1));
        assertFalse(late.wasOnTime());
    }
}