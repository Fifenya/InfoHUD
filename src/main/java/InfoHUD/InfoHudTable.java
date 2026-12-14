package InfoHUD;

import arc.Core;
import arc.graphics.Color;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import mindustry.ui.Styles;

public class InfoHudTable extends Table {
    private float updateTimer = 0f;

    public InfoHudTable() {
        background(Styles.black6);
        visible = Core.settings.getBool("infohud.enabled", true);
        pack();
        applyTransform();
    }

    private void applyTransform() {
        setPosition(
            Core.settings.getInt("infohud.posX", 100),
            Core.settings.getInt("infohud.posY", 100)
        );
        setScale(Core.settings.getInt("infohud.scale", 100) / 100f);
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        visible = Core.settings.getBool("infohud.enabled", true);
        applyTransform();
        if (!visible) return;

        float interval = Core.settings.getInt("infohud.updateInterval", 5) / 10f;
        updateTimer += delta;
        if (updateTimer < interval) return;
        updateTimer = 0f;

        rebuild();
    }

    private static String trim(float v) {
        String s = String.format(java.util.Locale.US, "%.1f", v);
        if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
        return s;
    }

    private static String fmt(float v) {
        if (Math.abs(v) >= 1_000_000f) return trim(v / 1_000_000f) + "M";
        if (Math.abs(v) >= 1_000f) return trim(v / 1_000f) + "k";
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

            String titleText = (sensor.customName != null && !sensor.customName.isEmpty())
                ? sensor.customName
                : sensor.block.localizedName; // <-- поле, без скобок

            Label title = new Label(titleText);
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
