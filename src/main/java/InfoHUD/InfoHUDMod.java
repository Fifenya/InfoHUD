package InfoHUD;

import arc.Core;
import arc.Events;
import arc.scene.ui.CheckBox;
import arc.scene.ui.Dialog;
import arc.scene.ui.Label;
import arc.scene.ui.Slider;
import arc.scene.ui.layout.Table;
import mindustry.Vars;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.game.EventType.WorldLoadEvent;
import mindustry.gen.Icon;
import mindustry.mod.Mod;
import mindustry.ui.Styles;

public class InfoHUDMod extends Mod {
    public static InfoHudTable hud;
    public static InfoWarningTable warning;

    @Override
    public void init() {
        Vars.ui.settings.addCategory("Инфо HUD", Icon.settings, table -> {
            // 1. Включение HUD
            CheckBox enabled = new CheckBox("Показывать HUD");
            enabled.setChecked(Core.settings.getBool("infohud.enabled", true));
            enabled.changed(() -> Core.settings.put("infohud.enabled", enabled.isChecked()));
            table.add(enabled).left().row();

            // 2. Ползунки с отображением текущего значения
            addSliderWithValue(table, "Интервал обновления", 1, 20, 1,
                "infohud.updateInterval", 5, s -> (s / 10f) + "с");
            addSliderWithValue(table, "Порог низкого заряда", 5, 50, 1,
                "infohud.lowBattery", 15, s -> s + "%");
            addSliderWithValue(table, "Громкость сирены", 0, 100, 5,
                "infohud.warningVolume", 70, s -> s + "%");
            addSliderWithValue(table, "Размер HUD", 50, 200, 5,
                "infohud.scale", 100, s -> s + "%");

            // 3. Кнопка редактирования положения HUD
            table.add(new Label("Положение HUD")).left().padTop(8).row();
            table.button("Редактировать положение", () -> showPositionEditor()).width(220f).left().row();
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

    private void addSliderWithValue(Table table, String label,
                                    int min, int max, int step, String key, int def,
                                    arc.func.Intp format) {
        table.add(new Label(label)).left().padTop(6).row();

        Slider slider = new Slider(min, max, step, false);
        slider.setValue(Core.settings.getInt(key, def));

        Label valueLabel = new Label(format.get((int)slider.getValue()));
        valueLabel.setColor(Styles.accentColor);

        slider.changed(() -> {
            int val = (int)slider.getValue();
            Core.settings.put(key, val);
            valueLabel.setText(format.get(val));
        });

        Table row = new Table();
        row.add(slider).width(160f);
        row.add(valueLabel).width(60f).padLeft(8);
        table.add(row).left().row();
    }

    private void showPositionEditor() {
        // Скрываем меню паузы
        boolean wasPaused = Vars.state.isPaused();
        if (wasPaused) {
            Vars.state.set(mindustry.core.GameState.State.playing);
        }

        // Включаем режим редактирования
        InfoHUDMod.hud.editMode = true;

        Dialog dialog = new Dialog("Редактирование HUD");
        dialog.cont.add(new Label("Перетаскивайте HUD пальцем по экрану.")).pad(10).row();
        dialog.cont.add(new Label("По завершении нажмите «Готово».")).pad(10).row();
        dialog.buttons.button("Готово", () -> {
            InfoHUDMod.hud.editMode = false;
            Core.settings.put("infohud.posX", (int)InfoHUDMod.hud.getX());
            Core.settings.put("infohud.posY", (int)InfoHUDMod.hud.getY());
            if (wasPaused) {
                Vars.state.set(mindustry.core.GameState.State.paused);
            }
            dialog.hide();
        }).size(120, 50);

        dialog.show();
    }
}
