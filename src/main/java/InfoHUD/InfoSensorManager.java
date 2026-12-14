package InfoHUD;

import arc.struct.Seq;

public class InfoSensorManager {
    public static final Seq<InfoSensorBlock.InfoSensorBuild> sensors = new Seq<>();

    public static void register(InfoSensorBlock.InfoSensorBuild build) {
        if (!sensors.contains(build, true)) {
            sensors.add(build);
        }
    }

    public static void unregister(InfoSensorBlock.InfoSensorBuild build) {
        sensors.remove(build, true);
    }
}
