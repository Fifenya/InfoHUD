package InfoHUD;

import arc.graphics.Color;
import arc.math.Mathf;
import arc.scene.event.Touchable;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.ui.Styles;

/** Мигающая надпись вверху экрана. */
public class InfoWarningTable extends Table {
    private final Label warnLabel;

    public InfoWarningTable() {
        setFillParent(true);
        top();
        touchable = Touchable.disabled;

        Table box = new Table();
        box.background(Styles.black6);
        box.margin(10f);

        warnLabel = new Label("");
        warnLabel.setFontScale(1.1f);
        box.add(warnLabel).pad(6f);
        add(box).padTop(90f);

        // именно visibility, а не visible в act(): у скрытых элементов act() не вызывается
        visibility = () -> !Vars.state.isPaused()
            && (InfoAlerts.powerAlarm || !InfoAlerts.criticalItems.isEmpty());
        visible = false;
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        String text = InfoAlerts.powerAlarm
            ? "⚠ ВНИМАНИЕ: ЭНЕРГИЯ УХОДИТ В МИНУС ⚠"
            : "⚠ ВНИМАНИЕ: КРИТИЧЕСКИ МАЛО РЕСУРСОВ ⚠";
        if (!warnLabel.textEquals(text)) warnLabel.setText(text);

        Tmp.c1.set(Color.scarlet).a(blink());
        warnLabel.setColor(Tmp.c1);
    }

    /** Прозрачность для мигания. */
    public static float blink() {
        return 0.25f + 0.75f * Mathf.absin(Time.time, 6f, 1f);
    }
}
