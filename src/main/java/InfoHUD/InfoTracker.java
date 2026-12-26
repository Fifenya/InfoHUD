package InfoHUD;

import mindustry.Vars;
import mindustry.type.Item;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

/** Замеры ресурсов ядра одной команды. */
class InfoTracker {
    /** Сколько замеров храним (примерно секунд): нужно для редких порций. */
    private static final int HISTORY = 241;

    private int[][] history = new int[0][]; // [предмет][замер], от старых к новым
    private final float[] times = new float[HISTORY];
    private float[] rates = new float[0];
    private boolean[] seen = new boolean[0];
    private int[] last = new int[0];
    private int lastCapacity = 0, samples = 0;
    private double lastSample = 0;

    /** Вызывается каждый кадр во время игры (не в паузе). */
    void update(CoreBuild core) {
        int size = Vars.content.items().size;
        if (rates.length != size) {
            samples = 0;
            history = new int[size][HISTORY];
            rates = new float[size];
            seen = new boolean[size];
            last = new int[size];
            lastCapacity = core.storageCapacity;
        }

        // Поставили или снесли хранилище (или ядро): игра переливает или обрезает запас.
        // Это не приток и не расход, поэтому сдвигаем на скачок всю историю.
        boolean resized = core.storageCapacity != lastCapacity;
        lastCapacity = core.storageCapacity;

        for (Item item : Vars.content.items()) {
            int curr = core.items.get(item);
            if (resized) {
                int jump = curr - last[item.id];
                for (int i = 0; i < HISTORY; i++) history[item.id][i] += jump;
            }
            last[item.id] = curr;
            if (curr > 0) seen[item.id] = true;
        }

        double now = InfoResourceManager.clock;
        if (samples > 0 && now - lastSample < 1.0 - 0.001) return;
        lastSample = now;

        if (samples == HISTORY) {
            System.arraycopy(times, 1, times, 0, HISTORY - 1);
            for (int[] h : history) System.arraycopy(h, 1, h, 0, HISTORY - 1);
            samples--;
        }
        times[samples] = (float) now;
        for (Item item : Vars.content.items()) {
            history[item.id][samples] = last[item.id];
            rates[item.id] = InfoLogic.rate(times, history[item.id], samples + 1);
        }
        samples++;
    }

    boolean ready() {
        return samples > 5;
    }

    float rate(int id) {
        return id < rates.length ? rates[id] : 0f;
    }

    boolean seen(int id) {
        return id < seen.length && seen[id];
    }
}
