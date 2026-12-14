package InfoHUD;

import arc.Core;
import arc.graphics.Color;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.util.Strings;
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

    private static String fmt(float v) {
        if (Math.abs(v) >= 1_000_000f) return Strings.fixed(v / 1_000_000f, 1) + "M";
        if (Math.abs(v) >= 1_000f) return Strings.fixed(v / 1_000f, 1) + "k";
        return Math.round(v) + "";
    }

    private void rebuild() {
        clearChildren();

        var list = InfoSensorManager.activeUnique();

        if (list.size == 0) {
            add(new Label("Нет датчиков энергии")).left().row();
            pack();
            return;
        }

        for (InfoSensorBlock.InfoSensorBuild sensor : list) {
            if (sensor == null || sensor.block == null) continue;

            Label title = new Label(sensor.block.localizedName);
            title.setColor(Color.orange);
            add(title).left().padBottom(2).row();

            if (!sensor.connected) {
                add(new Label("Нет подключения к сети")).color(Color.scarlet).left().row();
            } else {
                Color balColor = sensor.balance >= 0 ? Color.lime : Color.scarlet;

                add(new Label("Баланс: " + (sensor.balance >= 0 ? "+" : "") + fmt(sensor.balance) + "/с"))
                    .color(balColor).left().row();
                add(new Label("Произведено: " + fmt(sensor.produced) + "/с")).left().row();
                add(new Label("Нужно: " + fmt(sensor.needed) + "/с")).left().row();

                float pct = sensor.capacity > 0 ? sensor.stored / sensor.capacity * 100f : 0f;
                add(new Label("Хранение: " + fmt(sensor.stored) + " / " + fmt(sensor.capacity)
                    + " (" + Math.round(pct) + "%)")).left().row();
            }

            add(new Label("")).row();
        }

        pack();
    }
}
