package InfoHUD;

import mindustry.gen.Building;
import mindustry.world.blocks.power.PowerBlock;
import mindustry.world.blocks.power.PowerGraph;

public class InfoSensorBlock extends PowerBlock {
    public InfoSensorBlock(String name) {
        super(name);
        consumesPower = false;
        outputsPower = true;
        update = true;
        buildType = InfoSensorBuild::new;
    }

    public class InfoSensorBuild extends Building {
        public float balance, produced, needed, stored, capacity;
        public boolean connected = false;

        @Override
        public void updateTile() {
            super.updateTile();

            InfoSensorManager.register(this);

            if (power != null && power.graph != null) {
                connected = true;
                PowerGraph graph = power.graph;

                // PowerGraph отдаёт значения за тик -> переводим в /с (×60)
                balance = graph.getPowerBalance() * 60f;
                produced = graph.getLastPowerProduced() * 60f;
                needed = graph.getLastPowerNeeded() * 60f;

                // stored/capacity уже абсолютные (не умножаем)
                stored = graph.getLastPowerStored();
                capacity = graph.getLastCapacity();
            } else {
                connected = false;
                balance = produced = needed = stored = capacity = 0f;
            }
        }

        @Override
        public void onDestroyed() {
            super.onDestroyed();
            InfoSensorManager.unregister(this);
        }
    }
}
