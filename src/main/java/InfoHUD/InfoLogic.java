package InfoHUD;

/** Правила тревог без зависимостей от игры. */
public final class InfoLogic {
    public enum Level { GREEN, YELLOW, RED }

    private static final float EPS = 0.01f;
    /** Ресурс критичен, если при текущем расходе закончится за это время (секунды). */
    public static final float EMPTY_SOON = 60f;

    private InfoLogic() {}

    /**
     * @param seen был ли этот ресурс в ядре хотя бы раз (то, чего ещё не добывали, не тревожит)
     */
    public static Level level(int amount, float rate, int threshold, int capacity, boolean seen) {
        boolean low = amount <= threshold;
        boolean drainingFast = rate < -EPS && amount / -rate <= EMPTY_SOON;

        if (seen && (drainingFast || (low && rate <= EPS))) return Level.RED;

        boolean full = capacity > 0 && amount >= capacity;
        if (!low && (rate > EPS || full)) return Level.GREEN;

        return Level.YELLOW;
    }

    /**
     * Минус должен длиться не меньше delay секунд. Если в сети есть батареи, их заряд
     * ещё и должен опуститься до порога; без батарей хватает одного минуса.
     */
    public static boolean powerAlarm(float negativeTime, float delay,
                                     float stored, float capacity, float lowPct) {
        if (negativeTime < delay) return false;
        return capacity <= 0f || stored / capacity <= lowPct;
    }

    /** Новее ли версия latest (например "v1.2"), чем current. Теги не-версии игнорируются. */
    public static boolean isNewer(String latest, String current) {
        int[] a = version(latest), b = version(current);
        if (a == null || b == null) return false;
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0, y = i < b.length ? b[i] : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    private static int[] version(String text) {
        if (text == null || !text.matches("[vV]?\\d{1,6}(\\.\\d{1,6})*")) return null;
        String[] parts = text.replaceFirst("^[vV]", "").split("\\.");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) out[i] = Integer.parseInt(parts[i]);
        return out;
    }

    /** Сколько секунд подряд баланс сети отрицательный. */
    public static float negativeTime(float current, float balance, float delta) {
        return balance < -EPS ? current + delta : 0f;
    }
}
