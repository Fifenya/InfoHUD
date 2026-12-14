package InfoHUD;

import arc.struct.Seq;
import mindustry.world.blocks.power.PowerGraph;

public class InfoSensorManager {
    public static final Seq<InfoSensorBlock.InfoSensorBuild> sensors = new Seq<>();

    public static void register(InfoSensorBlock.InfoSensorBuild build) {
        if (!sensors.contains(build, true)) sensors.add(build);
    }

    public static void unregister(InfoSensorBlock.InfoSensorBuild build) {
        sensors.remove(build, true);
    }

    // Оставляет только валидные датчики и убирает дубли по одной и той же энергосети
    public static Seq<InfoSensorBlock.InfoSensorBuild> activeUnique() {
        sensors.removeAll(s -> s == null || s.tile == null || !s.isValid());

        Seq<InfoSensorBlock.InfoSensorBuild> out = new Seq<>();
        Seq<PowerGraph> seen = new Seq<>();

        for (InfoSensorBlock.InfoSensorBuild s : sensors) {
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
