package InfoHUD;

import arc.Core;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.gen.Icon;
import mindustry.gen.Unit;
import mindustry.ui.Styles;
import mindustry.world.blocks.power.PowerBlock;
import mindustry.world.blocks.power.PowerGraph;

public class InfoSensorBlock extends PowerBlock {
    public InfoSensorBlock(String name) {
        super(name);
        configurable = true;
        saveConfig = true;
        consumesPower = false;
        outputsPower = true;
        update = true;
        buildType = InfoSensorBuild::new;
        localizedName = Core.bundle.get("block.info-hud-info-sensor.name", "Датчик энергии");
        if (localizedName == null || localizedName.startsWith("block.")) {
            localizedName = "Датчик энергии";
        }
    }

    public class InfoSensorBuild extends Building {
        public float balance, produced, needed, stored, capacity;
        public boolean connected = false;
        public String customName = "";
        /** Сколько секунд подряд баланс отрицательный. */
        public float negativeTime = 0f;

        @Override
        public void updateTile() {
            super.updateTile();

            InfoSensorManager.register(this);

            if (power != null && power.graph != null) {
                connected = true;
                PowerGraph graph = power.graph;

                balance = graph.getPowerBalance() * 60f;
                produced = graph.getLastPowerProduced() * 60f;
                needed = graph.getLastPowerNeeded() * 60f;
                stored = graph.getLastPowerStored();
                capacity = graph.getLastCapacity();
            } else {
                connected = false;
                balance = produced = needed = stored = capacity = 0f;
            }
            negativeTime = InfoLogic.negativeTime(negativeTime, connected ? balance : 0f, Time.delta / 60f);

            // на клиенте верим замерам хоста
            float[] host = InfoNet.sensor(pos());
            if (host != null) {
                balance = host[0];
                produced = host[1];
                needed = host[2];
                stored = host[3];
                capacity = host[4];
                negativeTime = host[5];
                connected = host[6] > 0f;
            }
        }

        @Override
        public byte version() {
            return 1;
        }

        @Override
        public void write(Writes write) {
            super.write(write);
            write.str(customName);
        }

        @Override
        public void read(Reads read, byte revision) {
            super.read(read, revision);
            // в сохранениях старой версии мода названия нет
            if (revision >= 1) customName = read.str();
        }

        public Object config() {
            return customName;
        }

        public void configured(Unit builder, Object value) {
            if (value instanceof String str) {
                customName = str;
            }
        }

        @Override
        public void buildConfiguration(Table table) {
            table.button(Icon.pencil, Styles.cleari, () -> {
                Vars.ui.showTextInput("Название датчика", customName, 32, customName, str -> {
                    configure(str);
                });
                deselect();
            }).size(40f);
        }

        @Override
        public void onDestroyed() {
            super.onDestroyed();
            InfoSensorManager.unregister(this);
        }
    }
}
