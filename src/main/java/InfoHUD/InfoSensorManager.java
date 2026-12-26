package InfoHUD;

import arc.struct.Seq;
import mindustry.Vars;
import mindustry.world.blocks.power.PowerGraph;

public class InfoSensorManager {
    public static final Seq<InfoSensorBlock.InfoSensorBuild> sensors = new Seq<>();

    public static void register(InfoSensorBlock.InfoSensorBuild build) {
        if (!sensors.contains(build, true)) sensors.add(build);
    }

    public static void unregister(InfoSensorBlock.InfoSensorBuild build) {
        sensors.remove(build, true);
    }

    public static Seq<InfoSensorBlock.InfoSensorBuild> activeUnique() {
        sensors.removeAll(s -> s == null || s.tile == null || !s.isValid());

        Seq<InfoSensorBlock.InfoSensorBuild> out = new Seq<>();
        Seq<PowerGraph> seen = new Seq<>();

        for (InfoSensorBlock.InfoSensorBuild s : sensors) {
            // чужие датчики (PvP, кампания) не показываем и не слушаем
            if (Vars.player != null && s.team != Vars.player.team()) continue;

            PowerGraph g = (s.power != null) ? s.power.graph : null;
            if (g != null) {
                if (!seen.contains(g, true)) {
                    seen.add(g);
                    out.add(s);
                }
            } else {
                out.add(s);
            }
        }
        return out;
    }
}
