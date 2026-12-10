package com.bunon.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** F18 - which districts a courier serves. */
class CourierTest {

    @Test
    void listedDistrictsAreCoveredIgnoringCase() {
        Courier c = new Courier("Test", "Dhaka, Tangail", 100, 2, 80);
        assertTrue(c.coversDistrict("dhaka"));
        assertTrue(c.coversDistrict("Tangail"));
        assertFalse(c.coversDistrict("Sylhet"));
    }

    @Test
    void allMeansEveryDistrict() {
        Courier c = new Courier("Test", "ALL", 100, 2, 80);
        assertTrue(c.coversDistrict("Sylhet"));
    }

    @Test
    void blankDistrictIsNeverCovered() {
        Courier c = new Courier("Test", "ALL", 100, 2, 80);
        assertFalse(c.coversDistrict(null));
        assertFalse(c.coversDistrict(" "));
    }
}