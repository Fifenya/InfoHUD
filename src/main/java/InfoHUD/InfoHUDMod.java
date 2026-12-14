package InfoHUD;

import arc.Core;
import arc.Events;
import arc.scene.ui.CheckBox;
import arc.scene.ui.Label;
import arc.scene.ui.Slider;
import mindustry.Vars;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.game.EventType.WorldLoadEvent;
import mindustry.gen.Icon;
import mindustry.mod.Mod;

public class InfoHUDMod extends Mod {
    public static InfoHudTable hud;
    public static InfoWarningTable warning;

    @Override
    public void init() {
        Vars.ui.settings.addCategory("Инфо HUD", Icon.settings, table -> {
            CheckBox enabled = new CheckBox("Показывать HUD");
            enabled.setChecked(Core.settings.getBool("infohud.enabled", true));
            enabled.changed(() -> Core.settings.put("infohud.enabled", enabled.isChecked()));
            table.add(enabled).left().row();

            addSlider(table, "Интервал обновления (0.1с - 2с)", 1, 20, 1,
                "infohud.updateInterval", 5);
            addSlider(table, "Порог низкого заряда (5% - 50%)", 5, 50, 1,
                "infohud.lowBattery", 15);
            addSlider(table, "Громкость сирены (0% - 100%)", 0, 100, 5,
                "infohud.warningVolume", 70);
            addSlider(table, "Положение HUD X", 0, 1000, 10,
                "infohud.posX", 100);
            addSlider(table, "Положение HUD Y", 0, 1000, 10,
                "infohud.posY", 100);
            addSlider(table, "Размер HUD (50% - 200%)", 50, 200, 5,
                "infohud.scale", 100);
        });

        Events.on(ClientLoadEvent.class, e -> {
            Core.app.post(() -> {
                hud = new InfoHudTable();
                Vars.ui.hudGroup.addChild(hud);
                hud.toFront();

                warning = new InfoWarningTable();
                warning.loadSound();
                Vars.ui.hudGroup.addChild(warning);
                warning.toFront();
            });
        });

        Events.on(WorldLoadEvent.class, e -> InfoSensorManager.sensors.clear());
    }

    private void addSlider(arc.scene.ui.layout.Table table, String label,
                           int min, int max, int step, String key, int def) {
        table.add(new Label(label)).left().padTop(6f).row();
        Slider slider = new Slider(min, max, step, false);
        slider.setValue(Core.settings.getInt(key, def));
        slider.changed(() -> Core.settings.put(key, (int)slider.getValue()));
        table.add(slider).width(220f).left().row();
    }
}
