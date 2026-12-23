package com.devsurafel.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MoneyTest {

    @ParameterizedTest
    @CsvSource({"250, 250.00", "99.5, 99.50", "'1,200.75', 1200.75", "' 3 ', 3.00", "0.01, 0.01"})
    void parsesValidAmounts(String input, String expected) {
        assertEquals(new BigDecimal(expected), Money.parse(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "-1", "0", "0.00", "1.234", "1e3x", "2000000000"})
    void rejectsInvalidAmounts(String input) {
        assertThrows(IllegalArgumentException.class, () -> Money.parse(input));
    }
}
