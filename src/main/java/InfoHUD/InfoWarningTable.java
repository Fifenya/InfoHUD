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
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.ui.Styles;

public class InfoWarningTable extends Table {
    private Sound warnSound;
    private boolean warningActive = false;
    private final Label warnLabel;
    private float soundTimer = 0f;
    private static final float SOUND_INTERVAL = 2.0f;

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

    public void loadSound() {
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
            soundTimer = SOUND_INTERVAL;
        } else {
            Log.info("[InfoHUD] Тревога деактивирована");
            soundTimer = 0f;
            visible = false;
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

        if (warnSound != null) {
            soundTimer += delta;
            if (soundTimer >= SOUND_INTERVAL) {
                soundTimer = 0f;
                float vol = Core.settings.getInt("infohud.warningVolume", 70) / 100f;
                warnSound.play(vol);
                Log.info("[InfoHUD] Сирена play(vol=@)", vol);
            }
        }
    }
}
