package com.bunon.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** F14 - how a surplus is split between members. */
class LedgerServiceTest {

    private static BigDecimal sum(List<BigDecimal> values) {
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void equalSharesAddUpToTheExactTotal() {
        List<BigDecimal> shares = LedgerService.allocate(new BigDecimal("100.00"),
                List.of(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE));
        assertEquals(new BigDecimal("100.00"), sum(shares));
        assertEquals(new BigDecimal("33.34"), shares.get(0));
    }

    @Test
    void sharesFollowContributions() {
        List<BigDecimal> shares = LedgerService.allocate(new BigDecimal("25830.00"),
                List.of(new BigDecimal("5000"), new BigDecimal("3000"), new BigDecimal("2000")));
        assertEquals(List.of(new BigDecimal("12915.00"), new BigDecimal("7749.00"), new BigDecimal("5166.00")), shares);
    }

    @Test
    void amountsMustBePositiveNumbersWithTwoDecimals() {
        LedgerService service = new LedgerService(null, null, null);
        assertEquals(new BigDecimal("1250.50"), service.parseAmount("1,250.5"));
        assertThrows(IllegalArgumentException.class, () -> service.parseAmount("abc"));
        assertThrows(IllegalArgumentException.class, () -> service.parseAmount("0"));
        assertThrows(IllegalArgumentException.class, () -> service.parseAmount("1.234"));
    }
}
