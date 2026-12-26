package InfoHUD;

import arc.Core;
import mindustry.Vars;
import mindustry.game.Team;
import mindustry.type.Item;
import mindustry.type.Planet;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

public class InfoResourceManager {
    /** Окно усреднения скорости в замерах (примерно секундах): конвейеры подают ресурсы порциями. */
    private static final int WINDOW = 10;

    private static int[][] history = new int[0][];
    private static final float[] times = new float[WINDOW + 1];
    private static float[] rates = new float[0];
    private static boolean[] seen = new boolean[0];
    private static int samples = 0;
    private static float clock = 0f, sampleTimer = 0f;
    private static Team team;

    public static void reset() {
        history = new int[0][];
        rates = new float[0];
        seen = new boolean[0];
        samples = 0;
        clock = sampleTimer = 0f;
        team = null;
    }

    /** Вызывается только во время игры (не в паузе). */
    public static void update(float delta) {
        CoreBuild core = getCore();
        if (core == null) return;

        int size = Vars.content.items().size;
        if (rates.length != size || team != core.team) {
            reset();
            team = core.team;
            history = new int[WINDOW + 1][size];
            rates = new float[size];
            seen = new boolean[size];
        }

        for (Item item : Vars.content.items()) {
            if (core.items.get(item) > 0) seen[item.id] = true;
        }

        clock += delta;
        sampleTimer += delta;
        if (samples > 0 && sampleTimer < 1f) return;
        sampleTimer = 0f;

        int slot = samples % history.length;
        int oldest = samples < history.length ? 0 : (samples + 1) % history.length;
        times[slot] = clock;
        for (Item item : Vars.content.items()) {
            history[slot][item.id] = core.items.get(item);
            float dt = times[slot] - times[oldest];
            rates[item.id] = dt > 0f ? (history[slot][item.id] - history[oldest][item.id]) / dt : 0f;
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
