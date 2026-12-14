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

            // Регистрируем ВСЕГДА, даже если сети ещё нет
            InfoSensorManager.register(this);

            if (power != null && power.graph != null) {
                connected = true;
                PowerGraph graph = power.graph;
                balance = graph.getPowerBalance();
                produced = graph.getLastPowerProduced();
                needed = graph.getLastPowerNeeded();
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
