package ru.homeinventory.electrics;

/** Чистые функции расчёта загрузки сети. */
public final class LoadCalculator {

    private LoadCalculator() {
    }

    /** Меньше 80% — норма, 80–100% (включительно) — предупреждение, больше 100% — перегруз. */
    public static LoadStatus status(long totalWatts, Integer maxWatts) {
        if (maxWatts == null || maxWatts <= 0) {
            return LoadStatus.NO_LIMIT;
        }
        if (totalWatts > maxWatts) {
            return LoadStatus.OVERLOAD;
        }
        // целочисленно, без ошибок округления: total/max < 0.8  <=>  total*5 < max*4
        return totalWatts * 5 < (long) maxWatts * 4 ? LoadStatus.NORMAL : LoadStatus.WARNING;
    }

    /** Загрузка в процентах (округление к ближайшему); null, если лимит не задан. */
    public static Integer percent(long totalWatts, Integer maxWatts) {
        if (maxWatts == null || maxWatts <= 0) {
            return null;
        }
        return (int) Math.round(totalWatts * 100.0 / maxWatts);
    }
}
