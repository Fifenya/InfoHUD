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

    /** Сколько секунд подряд баланс сети отрицательный. */
    public static float negativeTime(float current, float balance, float delta) {
        return balance < -EPS ? current + delta : 0f;
    }
}
