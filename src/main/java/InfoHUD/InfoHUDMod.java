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

    @Override
    public void init() {
        Vars.ui.settings.addCategory(Core.bundle.get("infohud.category", "Info HUD"), Icon.settings, table -> {
            table.checkPref("infohud.enabled", true);
            table.sliderPref("infohud.updateInterval", 5, 1, 20, s -> (s / 10f) + "s");
        });

        Events.on(ClientLoadEvent.class, e -> {
            Core.app.post(() -> {
                hud = new InfoHudTable();
                Vars.ui.hudGroup.addChild(hud);
                hud.toFront();
            });
        });

        // Очищаем старые датчики при загрузке нового мира
        Events.on(WorldLoadEvent.class, e -> InfoSensorManager.sensors.clear());
    }
}
