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
    private static final float SOUND_INTERVAL = 10.0f;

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
        String[] names = {"warning", "sound/warning", "sounds/warning"};
        for (String n : names) {
            try {
                warnSound = Vars.tree.loadSound(n);
                if (warnSound != null) {
                    Log.info("[InfoHUD] Звук загружен: @", n);
                    return;
                }
            } catch (Throwable t) {
                Log.warn("[InfoHUD] Ошибка загрузки звука @: @", n, t.getMessage());
            }
        }
        if (warnSound == null) {
            Log.warn("[InfoHUD] Звуковой файл warning не найден в sound/ или sounds/");
        }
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

    @Override
    public void act(float delta) {
        super.act(delta);

        boolean enabled = Core.settings.getBool("infohud.enabled", true);
        boolean inGame = Vars.state.isGame() && !Vars.state.isPaused();

        if (!enabled || !inGame) {
            stopWarning();
            return;
        }

        float thresholdPct = Core.settings.getInt("infohud.lowBattery", 15) / 100f;
        boolean shouldWarn = false;

        for (InfoSensorBlock.InfoSensorBuild s : InfoSensorManager.activeUnique()) {
            if (s == null || !s.connected) continue;

            boolean lowCharge = s.capacity <= 0f || (s.stored / s.capacity) <= thresholdPct;
            boolean negative = s.balance < -0.01f;

            if (lowCharge && negative) {
                shouldWarn = true;
                break;
            }
        }

        if (shouldWarn) {
            if (!warningActive) startWarning();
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
                }
            }
        } else {
            stopWarning();
        }
    }

    private void startWarning() {
        warningActive = true;
        visible = true;
        soundTimer = 0f;
        Log.info("[InfoHUD] Тревога активирована");
        if (warnSound != null) {
            float vol = Core.settings.getInt("infohud.warningVolume", 70) / 100f;
            warnSound.play(vol);
        }
    }

    private void stopWarning() {
        warningActive = false;
        visible = false;
    }
}
