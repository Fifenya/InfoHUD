package InfoHUD;

import mindustry.world.blocks.power.PowerGraph;
import mindustry.world.blocks.power.PowerNode;

public class InfoSensorBlock extends PowerNode {
    public InfoSensorBlock(String name) {
        super(name);
        buildType = InfoSensorBuild::new;
    }

    public class InfoSensorBuild extends PowerNodeBuild {
        public float balance, produced, needed, stored, capacity;

        @Override
        public void updateTile() {
            super.updateTile();

            if (power == null || power.graph == null) return;

            PowerGraph graph = power.graph;
            balance = graph.getPowerBalance();
            produced = graph.getLastPowerProduced();
            needed = graph.getLastPowerNeeded();
            stored = graph.getLastPowerStored();
            capacity = graph.getLastCapacity();

            InfoSensorManager.register(this);
        }

        @Override
        public void onDestroyed() {
            super.onDestroyed();
            InfoSensorManager.unregister(this);
        }
    }
}
