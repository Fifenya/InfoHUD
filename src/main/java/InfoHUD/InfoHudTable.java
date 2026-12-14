package InfoHUD;

import arc.Core;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import mindustry.ui.Styles;

public class InfoHudTable extends Table {
    private float updateTimer = 0f;

    public InfoHudTable() {
        background(Styles.black6);
        visible = Core.settings.getBool("infohud.enabled", true);
        pack();
        setPosition(100, 100);
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        visible = Core.settings.getBool("infohud.enabled", true);
        if (!visible) return;

        float interval = Core.settings.getInt("infohud.updateInterval", 5) / 10f;
        updateTimer += delta;
        if (updateTimer < interval) return;
        updateTimer = 0f;

        rebuild();
    }

    private void rebuild() {
        clearChildren();

        // Удаляем датчики, которых больше нет на карте
        InfoSensorManager.sensors.removeAll(s -> s == null || s.tile == null || !s.isValid());

        if (InfoSensorManager.sensors.size == 0) {
            add(new Label("Нет датчиков энергии")).left().row();
            pack();
            return;
        }

        for (InfoSensorBlock.InfoSensorBuild sensor : InfoSensorManager.sensors) {
            if (sensor == null || sensor.block == null) continue;

            add(new Label(sensor.block.localizedName)).left().row();

            if (!sensor.connected) {
                add(new Label("Нет подключения к сети")).left().row();
            } else {
                add(new Label("Баланс: " + Math.round(sensor.balance))).left().row();
                add(new Label("Произведено: " + Math.round(sensor.produced))).left().row();
                add(new Label("Нужно: " + Math.round(sensor.needed))).left().row();
                add(new Label("Хранение: " + Math.round(sensor.stored) + " / " + Math.round(sensor.capacity))).left().row();
            }
            add(new Label("")).row();
        }

        pack();
    }
}
