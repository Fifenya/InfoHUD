package InfoHUD;

import arc.Core;
import arc.audio.Sound;
import arc.struct.Seq;
import arc.util.Log;
import mindustry.Vars;
import mindustry.type.Item;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

/** Следит за энергией и ресурсами каждый кадр и управляет сиреной. */
public class InfoAlerts {
    public static boolean powerAlarm = false;
    public static final Seq<Item> criticalItems = new Seq<>();

    private static Sound sound;
    /** Сирена ресурсов звучит выше, чтобы отличать её на слух. */
    private static final float RESOURCE_PITCH = 1.35f;

    private static boolean sirenOn = false;
    private static boolean sirenForPower = false;
    private static float sinceLast = 0f;

    public static void loadSound() {
        if (sound != null) return;
        String[] paths = {"sounds/warning.ogg", "sounds/warning.mp3", "sounds/warning.wav"};
        for (String p : paths) {
            var fh = Vars.tree.get(p);
            if (fh.exists()) {
                try {
                    sound = Core.audio.newSound(fh);
                    if (sound != null) {
                        Log.info("[InfoHUD] Звук загружен: @", p);
                        return;
                    }
                } catch (Throwable t) {
                    Log.warn("[InfoHUD] Ошибка загрузки @: @", p, t.getMessage());
                }
            }
        }
        Log.warn("[InfoHUD] Звуковой файл не найден в sounds/warning.(ogg|mp3|wav)");
    }

    public static boolean testSound() {
        loadSound();
        if (sound == null) return false;
        sound.stop();
        sound.play(volume());
        return true;
    }

    public static void reset() {
        powerAlarm = false;
        criticalItems.clear();
        stopSiren();
    }

    public static void update() {
        if (!Vars.state.isGame()) {
            reset();
            return;
        }
        // в паузе молчим, но накопленное время минуса не теряем
        if (Vars.state.isPaused()) {
            stopSiren();
            return;
        }

        float delta = Core.graphics.getDeltaTime();
        InfoResourceManager.update(delta);
        updatePower(delta);
        updateResources();
        updateSiren(delta);
    }

    private static void updatePower(float delta) {
        float delay = Core.settings.getInt("infohud.negativeDelay", 10);
        boolean needLow = Core.settings.getBool("infohud.requireLowBattery", false);
        float lowPct = Core.settings.getInt("infohud.lowBattery", 15) / 100f;

        powerAlarm = false;
        for (InfoSensorBlock.InfoSensorBuild s : InfoSensorManager.activeUnique()) {
            s.negativeTime = InfoLogic.negativeTime(s.negativeTime, s.connected ? s.balance : 0f, delta);
            if (s.negativeTime < delay) continue;

            boolean low = s.capacity <= 0f || s.stored / s.capacity <= lowPct;
            if (!needLow || low) powerAlarm = true;
        }
    }

    private static void updateResources() {
        criticalItems.clear();
        CoreBuild core = InfoResourceManager.getCore();
        if (core == null || !InfoResourceManager.ready()) return;
        if (!Core.settings.getBool("infohud.resourceAlarm", true)) return;

        for (Item item : Vars.content.items()) {
            if (InfoResourceManager.listed(item)
                && InfoResourceManager.level(core, item) == InfoLogic.Level.RED) {
                criticalItems.add(item);
            }
        }
    }

    private static void updateSiren(float delta) {
        boolean resources = !criticalItems.isEmpty();
        if (!powerAlarm && !resources) {
            stopSiren();
            return;
        }

        loadSound();
        if (sound == null) return;

        // энергия важнее: при её тревоге звучит только она
        boolean power = powerAlarm;
        float pitch = power ? 1f : RESOURCE_PITCH;
        float interval = power
            ? Core.settings.getInt("infohud.sirenInterval", 9)
            : Core.settings.getInt("infohud.resourceSirenInterval", 30);
        // не обрываем запись на середине
        interval = Math.max(interval, sound.getLength() / pitch);

        sinceLast += delta;
        if (!sirenOn || (power && !sirenForPower) || sinceLast >= interval) {
            sound.stop();
            sound.play(volume(), pitch, 0f);
            sirenOn = true;
            sirenForPower = power;
            sinceLast = 0f;
        }
    }

    private static void stopSiren() {
        if (!sirenOn) return; // не глушим кнопку проверки звука в настройках
        sirenOn = false;
        if (sound != null) sound.stop();
    }

    private static float volume() {
        return Core.settings.getInt("infohud.warningVolume", 70) / 100f;
    }
}
