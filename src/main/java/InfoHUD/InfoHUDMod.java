package InfoHUD;

import arc.Core;
import arc.Events;
import arc.scene.ui.CheckBox;
import arc.scene.ui.Label;
import arc.scene.ui.Slider;
import arc.scene.ui.layout.Table;
import mindustry.Vars;
import mindustry.core.GameState;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.game.EventType.StateChangeEvent;
import mindustry.game.EventType.Trigger;
import mindustry.game.EventType.WorldLoadEvent;
import mindustry.gen.Icon;
import mindustry.graphics.Pal;
import mindustry.mod.Mod;
import mindustry.ui.Styles;

public class InfoHUDMod extends Mod {
    public static InfoHudTable hud;
    public static InfoWarningTable warning;
    private static Table editBar;

    public interface IntToString {
        String get(int value);
    }

    @Override
    public void init() {
        InfoNet.init();
        // часы должны идти раньше всех замеров
        Events.run(Trigger.update, InfoResourceManager::advanceClock);
        Events.run(Trigger.update, InfoNet::hostUpdate);

        // выделенный сервер: интерфейса нет, только замеры и рассылка
        if (Vars.headless) {
            Events.on(WorldLoadEvent.class, e -> {
                InfoSensorManager.sensors.clear();
                InfoResourceManager.reset();
            });
            return;
        }

        Vars.ui.settings.addCategory("Инфо HUD", Icon.settings, table -> {
            CheckBox enabled = new CheckBox("Показывать HUD");
            enabled.setChecked(Core.settings.getBool("infohud.enabled", true));
            enabled.changed(() -> Core.settings.put("infohud.enabled", enabled.isChecked()));
            table.add(enabled).left().row();

            addSliderWithValue(table, "Шаблон отображения", 0, 2, 1,
                "infohud.template", 0, s -> switch (s) {
                    case 0 -> "Подробный";
                    case 1 -> "Компактный";
                    case 2 -> "Значки";
                    default -> "";
                });
            addSliderWithValue(table, "Интервал обновления", 1, 20, 1,
                "infohud.updateInterval", 5, s -> (s / 10f) + "с");
            addSliderWithValue(table, "Сирена энергии: минус дольше", 1, 120, 1,
                "infohud.negativeDelay", 10, s -> s + "с");
            addSliderWithValue(table, "Порог заряда (если есть батареи)", 5, 50, 1,
                "infohud.lowBattery", 15, s -> s + "%");
            addSliderWithValue(table, "Громкость сирены", 0, 100, 5,
                "infohud.warningVolume", 70, s -> s + "%");
            addSliderWithValue(table, "Повтор сирены энергии", 9, 60, 1,
                "infohud.sirenInterval", 9, s -> s + "с");
            addSliderWithValue(table, "Размер HUD", 50, 200, 5,
                "infohud.scale", 100, s -> s + "%");

            CheckBox showRes = new CheckBox("Показывать список ресурсов");
            showRes.setChecked(Core.settings.getBool("infohud.showResources", true));
            showRes.changed(() -> Core.settings.put("infohud.showResources", showRes.isChecked()));
            table.add(showRes).left().padTop(6).row();

            addSliderWithValue(table, "Порог риска ресурсов", 10, 1000, 10,
                "infohud.resourceThreshold", 100, s -> s + "");
            addCheck(table, "Сирена и мигание для ресурсов", "infohud.resourceAlarm", true);
            addSliderWithValue(table, "Повтор сирены ресурсов", 10, 120, 5,
                "infohud.resourceSirenInterval", 30, s -> s + "с");

            table.button("Проверить звук сирены", () -> {
                boolean ok = InfoAlerts.testSound();
                Vars.ui.showInfoToast(ok ? "Звук воспроизводится" : "Звук не загружен (sounds/warning.mp3)", 2f);
            }).width(220f).left().padTop(6).row();

            addCheck(table, "Проверять обновления", "infohud.checkUpdates", true);
            table.button("Проверить обновления", () -> InfoUpdater.check(true))
                .width(220f).left().padTop(6).row();

            table.add(new Label("Положение HUD")).left().padTop(8).row();
            table.button("Редактировать положение", () -> showPositionEditor()).width(220f).left().row();
        });

        Events.on(ClientLoadEvent.class, e -> {
            Core.app.post(() -> {
                InfoAlerts.loadSound();

                hud = new InfoHudTable();
                Vars.ui.hudGroup.addChild(hud);
                hud.toFront();

                warning = new InfoWarningTable();
                Vars.ui.hudGroup.addChild(warning);
                warning.toFront();

                InfoUpdater.init();
            });
        });

        // тревоги считаются здесь, а не в act() таблиц: так они работают и при скрытом HUD
        Events.run(Trigger.update, InfoAlerts::update);

        // выход в меню во время редактирования положения
        Events.on(StateChangeEvent.class, e -> {
            if (e.to == GameState.State.menu) closePositionEditor(false);
        });

        Events.on(WorldLoadEvent.class, e -> {
            InfoSensorManager.sensors.clear();
            InfoResourceManager.reset();
            InfoAlerts.reset();
        });
    }

    private void addCheck(Table table, String label, String key, boolean def) {
        CheckBox box = new CheckBox(label);
        box.setChecked(Core.settings.getBool(key, def));
        box.changed(() -> Core.settings.put(key, box.isChecked()));
        table.add(box).left().padTop(6).row();
    }

    private void addSliderWithValue(Table table, String label,
                                    int min, int max, int step, String key, int def,
                                    IntToString format) {
        table.add(new Label(label)).left().padTop(6).row();

        Slider slider = new Slider(min, max, step, false);
        slider.setValue(Core.settings.getInt(key, def));

        Label valueLabel = new Label(format.get((int) slider.getValue()));
        valueLabel.setColor(Pal.accent);

        slider.changed(() -> {
            int val = (int) slider.getValue();
            Core.settings.put(key, val);
            valueLabel.setText(format.get(val));
        });

        Table row = new Table();
        row.add(slider).width(160f);
        row.add(valueLabel).width(60f).padLeft(8);
        table.add(row).left().row();
    }

    private void showPositionEditor() {
        if (!Vars.state.isGame()) {
            Vars.ui.showInfoToast("Запустите игру, чтобы редактировать HUD", 3f);
            return;
        }

        Vars.ui.settings.hide();
        Vars.ui.paused.hide();
        if (Vars.state.isPaused()) {
            Vars.state.set(GameState.State.playing);
        }

        if (hud == null) {
            hud = new InfoHudTable();
            Vars.ui.hudGroup.addChild(hud);
        }

        hud.startEdit();

        if (editBar != null) editBar.remove();
        editBar = new Table();
        editBar.background(Styles.black6);
        editBar.margin(8f);
        editBar.add(new Label("Перетащите HUD")).color(Pal.accent).padRight(12f);
        editBar.button("Сохранить", () -> {
            closePositionEditor(true);
            Vars.ui.showInfoToast("Положение HUD сохранено", 2f);
        }).size(130f, 48f);

        editBar.pack();
        editBar.setPosition(
            Core.graphics.getWidth() / 2f - editBar.getWidth() / 2f,
            Core.graphics.getHeight() - 180f
        );
        Vars.ui.hudGroup.addChild(editBar);
        editBar.toFront();
    }

    private void closePositionEditor(boolean save) {
        if (hud != null && hud.editMode) {
            if (save) {
                Core.settings.put("infohud.posX", (int) hud.x);
                Core.settings.put("infohud.posY", (int) hud.y);
            }
            hud.stopEdit();
        }
        if (editBar != null) {
            editBar.remove();
            editBar = null;
        }
    }
}
