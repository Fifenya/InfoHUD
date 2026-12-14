package InfoHUD;

import arc.Core;
import arc.Events;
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
        Vars.ui.settings.addCategory(Core.bundle.get("infohud.category", "Инфо HUD"), Icon.settings, table -> {
            table.checkPref("infohud.enabled", true);
            table.sliderPref("infohud.updateInterval", 5, 1, 20, s -> (s / 10f) + "s");
            table.sliderPref("infohud.lowBattery", 15, 5, 50, s -> s + "%");
            table.sliderPref("infohud.warningVolume", 70, 0, 100, s -> s + "%");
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
}
