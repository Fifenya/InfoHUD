package InfoHUD;

import arc.Core;
import arc.audio.Sound;
import arc.graphics.Color;
import arc.math.Mathf;
import arc.scene.event.Touchable;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.util.Log;
import arc.util.Time;
import arc.util.Timer;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.ui.Styles;

public class InfoWarningTable extends Table {
    private static Sound warnSound;
    private boolean warningActive = false;
    private final Label warnLabel;
    private Timer.Task soundTask;

    public InfoWarningTable() {
        setFillParent(true);
        top();
        touchable = Touchable.disabled;

        Table box = new Table();
        box.background(Styles.black6);
        box.margin(10f);

        warnLabel = new Label("⚠ ВНИМАНИЕ: НИЗКИЙ ЗАРЯД И ДЕФИЦИТ ЭНЕРГИИ ⚠");
        warnLabel.setFontScale(1.1f);
        box.add(warnLabel).pad(6f);
        add(box).padTop(90f);

        visible = false;
    }

    public static void loadSound() {
        if (warnSound != null) return;
        String[] paths = {
            "sounds/warning.ogg", "sounds/warning.mp3", "sounds/warning.wav"
        };
        for (String p : paths) {
            var fh = Vars.tree.get(p);
            if (fh.exists()) {
                try {
                    warnSound = Core.audio.newSound(fh);
                    if (warnSound != null) {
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

    public boolean testSound() {
        if (warnSound == null) loadSound();
        if (warnSound != null) {
            warnSound.stop();
            warnSound.play(1f);
            Log.info("[InfoHUD] Тест звука");
            return true;
        }
        return false;
    }

    public void setWarningActive(boolean active) {
        if (active == warningActive) return;
        warningActive = active;

        if (active) {
            Log.info("[InfoHUD] Тревога активирована");
            playSirenNow();
            startSoundTimer();
        } else {
            Log.info("[InfoHUD] Тревога деактивирована");
            stopSoundTimer();
            if (warnSound != null) warnSound.stop();
            visible = false;
        }
    }

    /** Принудительная остановка тревоги и звука (при выходе в меню, паузе и т.д.) */
    public void forceStop() {
        if (!warningActive && soundTask == null) return;
        Log.info("[InfoHUD] Принудительная остановка тревоги");
        warningActive = false;
        stopSoundTimer();
        if (warnSound != null) warnSound.stop();
        visible = false;
    }

    private void playSirenNow() {
        if (warnSound == null) loadSound();
        if (warnSound != null) {
            float vol = Core.settings.getInt("infohud.warningVolume", 70) / 100f;
            warnSound.stop();
            warnSound.play(vol);
            Log.info("[InfoHUD] Сирена play(vol=@)", vol);
        } else {
            Log.warn("[InfoHUD] Сирена: warnSound == null");
        }
    }

    private void startSoundTimer() {
        stopSoundTimer();
        float interval = Core.settings.getInt("infohud.sirenInterval", 8);
        if (interval < 1f) interval = 1f;
        soundTask = Timer.schedule(() -> {
            if (warningActive) playSirenNow();
        }, interval, interval);
    }

    private void stopSoundTimer() {
        if (soundTask != null) {
            soundTask.cancel();
            soundTask = null;
        }
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        if (!warningActive) {
            visible = false;
            return;
        }

        float pulse = 0.55f + 0.45f * Mathf.absin(Time.time / 180f, 1f);
        Tmp.c1.set(Color.scarlet).a(pulse);
        warnLabel.setColor(Tmp.c1);
        visible = true;
    }
}
