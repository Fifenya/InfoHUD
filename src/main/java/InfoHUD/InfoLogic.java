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

    /** Обычное окно усреднения, секунды. */
    private static final float WINDOW = 10f;

    /**
     * Скорость изменения запаса по замерам (раз в секунду, от старых к новым).
     * Обычно это среднее за 10 секунд. Если ресурс приходит или уходит редкими равными
     * порциями (пластановый конвейер на малой скорости), скорость считается между порциями,
     * иначе цифра прыгала бы между нулём и всплеском.
     */
    public static float rate(float[] times, int[] counts, int n) {
        if (n < 2) return 0f;
        float now = times[n - 1];

        int start = n - 1;
        while (start > 0 && now - times[start - 1] <= WINDOW + 0.5f) start--;
        if (start == n - 1) start = n - 2;
        float plain = (counts[n - 1] - counts[start]) / (now - times[start]);

        // три последних изменения запаса: at[0] самое новое
        int[] at = new int[3];
        int found = 0, recent = 0;
        for (int i = n - 1; i > 0 && found < 3; i--) {
            if (counts[i] == counts[i - 1]) continue;
            at[found++] = i;
            if (i > start) recent++;
        }
        if (found < 3 || recent >= 3) return plain;

        int d0 = counts[at[0]] - counts[at[0] - 1];
        int d1 = counts[at[1]] - counts[at[1] - 1];
        float g0 = times[at[0]] - times[at[1]], g1 = times[at[1]] - times[at[2]];
        boolean regular = (d0 > 0) == (d1 > 0) && Math.max(g0, g1) <= 2f * Math.min(g0, g1) + 1f;
        // порции перестали идти: возвращаемся к обычному окну
        if (!regular || now - times[at[0]] > 1.5f * Math.max(g0, g1) + 1f) return plain;

        return (counts[at[0]] - counts[at[2]]) / (g0 + g1);
    }

    /** Сколько секунд подряд баланс сети отрицательный. */
    public static float negativeTime(float current, float balance, float delta) {
        return balance < -EPS ? current + delta : 0f;
    }
}
