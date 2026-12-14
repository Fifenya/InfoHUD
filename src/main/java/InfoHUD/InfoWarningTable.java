package InfoHUD;

import arc.Core;
import arc.audio.AudioSource;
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
    private AudioSource warnSource;
    private Sound warnSound;
    private boolean warningActive = false;
    private boolean soundPlaying = false;
    private final Label warnLabel;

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
        String[] names = {
            "sound/warning.ogg", "sound/warning.mp3", "sound/warning.wav",
            "sounds/warning.ogg", "sounds/warning.mp3", "sounds/warning.wav"
        };
        for (String n : names) {
            var fh = Vars.tree.get(n);
            if (fh.exists()) {
                try {
                    warnSource = Core.audio.newAudioSource(fh);
                } catch (Throwable t) {
                    Log.warn("[InfoHUD] Ошибка newAudioSource: @", t.getMessage());
                }
                if (warnSource != null) {
                    Log.info("[InfoHUD] AudioSource загружен: @", n);
                    return;
                }
                try {
                    warnSound = Core.audio.newSound(fh);
                } catch (Throwable t) {
                    Log.warn("[InfoHUD] Ошибка newSound: @", t.getMessage());
                }
                if (warnSound != null) {
                    Log.info("[InfoHUD] Sound загружен: @", n);
                    return;
                }
            }
        }
        Log.warn("[InfoHUD] Звуковой файл warning не найден в sound/ или sounds/");
    }

    public boolean testSound() {
        if (warnSource == null && warnSound == null) loadSound();
        if (warnSource != null) {
            Core.audio.play(warnSource, 1f, 1f, 0f, false);
            Log.info("[InfoHUD] Тест звука (AudioSource)");
            return true;
        }
        if (warnSound != null) {
            warnSound.play(1f);
            Log.info("[InfoHUD] Тест звука (Sound)");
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
        } else {
            stopWarning();
        }
    }

    private void startWarning() {
        warningActive = true;
        visible = true;
        Log.info("[InfoHUD] Тревога активирована");
        if (!soundPlaying) {
            float vol = Core.settings.getInt("infohud.warningVolume", 70) / 100f;
            if (warnSource != null) {
                Core.audio.play(warnSource, vol, 1f, 0f, true);
                soundPlaying = true;
                Log.info("[InfoHUD] Запуск сирены (AudioSource loop)");
            } else if (warnSound != null) {
                warnSound.loop(vol);
                soundPlaying = true;
                Log.info("[InfoHUD] Запуск сирены (Sound loop)");
            }
        }
    }

    private void stopWarning() {
        warningActive = false;
        visible = false;
        if (soundPlaying) {
            if (warnSource != null) {
                Core.audio.stop(warnSource);
            } else if (warnSound != null) {
                warnSound.stop();
            }
            soundPlaying = false;
        }
    }
}
