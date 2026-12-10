package com.bunon.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** F18 - reading the delivery district out of a free-text address. */
class ShipmentServiceTest {

    @Test
    void findsTheDistrictAtTheEndOfAnAddress() {
        assertEquals("Dhaka", ShipmentService.districtIn("House 12, Road 4, Dhanmondi, Dhaka"));
    }

    @Test
    void understandsOldSpellings() {
        assertEquals("Chattogram", ShipmentService.districtIn("Agrabad, Chittagong"));
        assertEquals("Cumilla", ShipmentService.districtIn("Station Road, Comilla"));
    }

    @Test
    void returnsNullWhenNoDistrictIsFound() {
        assertNull(ShipmentService.districtIn("Somewhere unknown"));
        assertNull(ShipmentService.districtIn(""));
        assertNull(ShipmentService.districtIn(null));
    }
}