package InfoHUD;

import arc.Core;
import mindustry.Vars;
import mindustry.game.Team;
import mindustry.type.Item;
import mindustry.type.Planet;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

public class InfoResourceManager {
    /** Сколько замеров храним (примерно секунд): нужно для редких порций. */
    private static final int HISTORY = 241;

    private static int[][] history = new int[0][]; // [предмет][замер], от старых к новым
    private static final float[] times = new float[HISTORY];
    private static float[] rates = new float[0];
    private static boolean[] seen = new boolean[0];
    private static int[] last = new int[0];
    private static int lastCapacity = 0, samples = 0;
    private static double lastSample = 0;
    private static Team team;

    public static void reset() {
        history = new int[0][];
        rates = new float[0];
        seen = new boolean[0];
        last = new int[0];
        lastCapacity = samples = 0;
        lastSample = 0;
        team = null;
    }

    /** Вызывается каждый кадр во время игры (не в паузе). */
    public static void update() {
        CoreBuild core = getCore();
        if (core == null) return;

        int size = Vars.content.items().size;
        if (rates.length != size || team != core.team) {
            reset();
            team = core.team;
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

        // время игровое: при низком FPS игра замедляется вместе с конвейерами
        double now = Vars.state.tick / 60.0;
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

    /** true, когда замеров достаточно, чтобы доверять скорости. */
    public static boolean ready() {
        return samples > 5;
    }

    public static CoreBuild getCore() {
        if (Vars.state == null || Vars.player == null) return null;
        var data = Vars.state.teams.get(Vars.player.team());
        if (data == null) return null;
        return data.core();
    }

    public static float rate(Item item) {
        if (item == null || item.id >= rates.length) return 0f;
        return rates[item.id];
    }

    private static boolean seen(Item item) {
        return item.id < seen.length && seen[item.id];
    }

    /** Ресурсы текущей планеты и всё, что уже побывало в ядре. */
    public static boolean listed(Item item) {
        if (seen(item)) return true;
        Planet planet = Vars.state.getPlanet();
        return !item.isHidden() && item.isOnPlanet(planet);
    }

    public static InfoLogic.Level level(CoreBuild core, Item item) {
        // при бесконечных ресурсах (песочница) следить не за чем
        if (Vars.state.rules.infiniteResources || core.team.rules().infiniteResources) {
            return InfoLogic.Level.GREEN;
        }
        return InfoLogic.level(core.items.get(item), rate(item),
            Core.settings.getInt("infohud.resourceThreshold", 100),
            core.storageCapacity, seen(item));
    }
}
