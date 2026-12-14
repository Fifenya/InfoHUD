package InfoHUD;

import mindustry.Vars;
import mindustry.type.Item;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

public class InfoResourceManager {
    private static float[] prev = new float[0];
    private static float[] rates = new float[0];
    private static float sampleTimer = 0f;
    private static boolean initialized = false;

    public static void reset() {
        initialized = false;
        sampleTimer = 0f;
        prev = new float[0];
        rates = new float[0];
    }

    public static void update(float delta) {
        if (!Vars.state.isGame() || Vars.state.isPaused() || Vars.player == null) return;

        CoreBuild core = getCore();
        if (core == null) return;

        int size = Vars.content.items().size;
        if (prev.length != size) {
            prev = new float[size];
            rates = new float[size];
            initialized = false;
        }

        if (!initialized) {
            for (Item item : Vars.content.items()) {
                prev[item.id] = core.items.get(item);
            }
            initialized = true;
            sampleTimer = 0f;
            return;
        }

        sampleTimer += delta;
        if (sampleTimer >= 1f) {
            float dt = sampleTimer;
            for (Item item : Vars.content.items()) {
                float curr = core.items.get(item);
                rates[item.id] = (curr - prev[item.id]) / dt;
                prev[item.id] = curr;
            }
            sampleTimer = 0f;
        }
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
}
