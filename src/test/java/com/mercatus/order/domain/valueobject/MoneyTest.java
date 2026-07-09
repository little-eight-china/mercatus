package com.mercatus.order.domain.valueobject;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {

    @Test
    void addAndMultiplyUseScaleTwo() {
        Money a = Money.ofYuan("10.1", "CNY");
        Money b = Money.ofYuan("0.2", "CNY");
        assertEquals(Money.ofYuan("10.30", "CNY"), a.add(b));
        assertEquals(Money.ofYuan("20.20", "CNY"), a.multiply(2));
    }

    @Test
    void rejectsCurrencyMismatch() {
        assertThrows(IllegalArgumentException.class,
            () -> Money.ofYuan("1", "CNY").add(Money.ofYuan("1", "USD")));
    }
}
