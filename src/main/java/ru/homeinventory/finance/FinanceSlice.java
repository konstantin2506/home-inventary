package ru.homeinventory.finance;

import java.math.BigDecimal;

/** Строка разбивки: подпись, сумма в рублях и число вещей (включая вещи без цены). */
public record FinanceSlice(String label, BigDecimal total, long count) {
}
