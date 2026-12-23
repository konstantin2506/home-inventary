package ru.homeinventory.electrics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LoadCalculatorTest {

    @ParameterizedTest
    @CsvSource({
            "0,1000,NORMAL",
            "799,1000,NORMAL",
            "800,1000,WARNING",   // ровно 80%
            "999,1000,WARNING",
            "1000,1000,WARNING",  // ровно 100%
            "1001,1000,OVERLOAD",
            "79,100,NORMAL",
            "80,100,WARNING",
            "101,100,OVERLOAD"
    })
    void thresholds(long total, int max, LoadStatus expected) {
        assertEquals(expected, LoadCalculator.status(total, max));
    }

    @Test
    void noLimit() {
        assertEquals(LoadStatus.NO_LIMIT, LoadCalculator.status(5000, null));
        assertNull(LoadCalculator.percent(5000, null));
    }

    @Test
    void percentIsRounded() {
        assertEquals(80, LoadCalculator.percent(800, 1000));
        assertEquals(33, LoadCalculator.percent(1, 3));
        assertEquals(141, LoadCalculator.percent(1410, 1000));
    }
}
