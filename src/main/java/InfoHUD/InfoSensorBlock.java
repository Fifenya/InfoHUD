package InfoHUD;

import arc.Core;
import arc.scene.ui.layout.Table;
import mindustry.Vars;
import mindustry.gen.Building;
import mindustry.gen.Icon;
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
    }

    @Override
    public String localizedName() {
        return Core.bundle.get("block." + name + ".name", "Датчик энергии");
    }

    public class InfoSensorBuild extends Building {
        public float balance, produced, needed, stored, capacity;
        public boolean connected = false;
        public String customName = "";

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
        }

        @Override
        public Object config() {
            return customName;
        }

        @Override
        public void configured(Object value) {
            if (value instanceof String str) {
                customName = str;
            }
        }

        @Override
        public void buildConfiguration(Table table) {
            table.button(Icon.pencil, Styles.cleari, () -> {
                Vars.ui.showTextInput("Название датчика", customName, 32, str -> {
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
