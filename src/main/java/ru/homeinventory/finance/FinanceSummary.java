package ru.homeinventory.finance;

import java.math.BigDecimal;
import java.util.List;

/**
 * Стоимость имущества в рублях. Списанные (ARCHIVED) не учитываются, вещи без цены дают 0.
 *
 * @param itemCount   сколько вещей учтено
 * @param pricedCount у скольких из них указана цена
 */
public record FinanceSummary(
        BigDecimal total,
        long itemCount,
        long pricedCount,
        List<FinanceSlice> byRoom,
        List<FinanceSlice> byCategory,
        List<FinanceSlice> byYear) {
}
