package InfoHUD;

import arc.Core;
import arc.graphics.Color;
import arc.input.KeyCode;
import arc.math.Mathf;
import arc.scene.event.InputEvent;
import arc.scene.event.InputListener;
import arc.scene.event.Touchable;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.util.Tmp;
import arc.scene.style.TextureRegionDrawable;
import mindustry.gen.Tex;
import mindustry.graphics.Pal;
import mindustry.ui.Styles;

public class InfoHudTable extends Table {
    private float updateTimer = 0f;
    public boolean editMode = false;
    private float dragParentX, dragParentY;
    private float dragStartX, dragStartY;

    public InfoHudTable() {
        background(Styles.black6);
        touchable = Touchable.disabled;
        visible = Core.settings.getBool("infohud.enabled", true);
        pack();
        applyTransform();

        addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, KeyCode button) {
                if (editMode && parent != null) {
                    Tmp.v1.set(event.stageX, event.stageY);
                    parent.stageToLocalCoordinates(Tmp.v1);
                    dragParentX = Tmp.v1.x;
                    dragParentY = Tmp.v1.y;
                    dragStartX = InfoHudTable.this.x;
                    dragStartY = InfoHudTable.this.y;
                    return true;
                }
                return false;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                if (editMode && parent != null) {
                    Tmp.v1.set(event.stageX, event.stageY);
                    parent.stageToLocalCoordinates(Tmp.v1);
                    float newX = dragStartX + (Tmp.v1.x - dragParentX);
                    float newY = dragStartY + (Tmp.v1.y - dragParentY);
                    setPosition(newX, newY);
                }
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, KeyCode button) {
                if (editMode) {
                    Core.settings.put("infohud.posX", (int) InfoHudTable.this.x);
                    Core.settings.put("infohud.posY", (int) InfoHudTable.this.y);
                }
            }
        });
    }

    public void startEdit() {
        editMode = true;
        visible = true;
        touchable = Touchable.enabled;
        setBackground(((TextureRegionDrawable) Tex.whiteui).tint(Pal.accent.cpy().a(0.35f)));
        margin(8f);
        pack();
        rebuild();
        toFront();
    }

    public void stopEdit() {
        editMode = false;
        touchable = Touchable.disabled;
        setBackground(Styles.black6);
        margin(0f);
        pack();
        applyTransform();
    }

    private void applyTransform() {
        setPosition(
            Core.settings.getInt("infohud.posX", 100),
            Core.settings.getInt("infohud.posY", 100)
        );
        setScale(Core.settings.getInt("infohud.scale", 100) / 100f);
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        visible = editMode || Core.settings.getBool("infohud.enabled", true);
        if (!visible) return;

        if (!editMode) {
            applyTransform();
        }

        float interval = Core.settings.getInt("infohud.updateInterval", 5) / 10f;
        updateTimer += delta;
        if (updateTimer < interval) return;
        updateTimer = 0f;

        rebuild();
    }

    private static String trim(float v) {
        String s = String.format(java.util.Locale.US, "%.1f", v);
        if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
        return s;
    }

    private static String fmt(float v) {
        if (Math.abs(v) >= 1_000_000f) return trim(v / 1_000_000f) + "M";
        if (Math.abs(v) >= 1_000f) return trim(v / 1_000f) + "k";
        return Math.round(v) + "";
    }

    private void rebuild() {
        clearChildren();

        if (editMode) {
            Label hint = new Label("✎ ПЕРЕТАЩИТЕ HUD");
            hint.setColor(Pal.accent);
            add(hint).left().padBottom(4).row();
        }

        var list = InfoSensorManager.activeUnique();

        if (list.size == 0) {
            add(new Label("Нет датчиков энергии")).left().row();
            pack();
            return;
        }

        for (InfoSensorBlock.InfoSensorBuild sensor : list) {
            if (sensor == null || sensor.block == null) continue;

            String titleText = (sensor.customName != null && !sensor.customName.isEmpty())
                ? sensor.customName
                : sensor.block.localizedName;

            Label title = new Label(titleText);
            title.setColor(Color.orange);
            add(title).left().padBottom(2).row();

            if (!sensor.connected) {
                add(new Label("Нет подключения к сети")).color(Color.scarlet).left().row();
            } else {
                Color balColor = sensor.balance >= 0 ? Color.lime : Color.scarlet;

                add(new Label("Баланс: " + (sensor.balance >= 0 ? "+" : "") + fmt(sensor.balance) + "/с"))
                    .color(balColor).left().row();
                add(new Label("Произведено: " + fmt(sensor.produced) + "/с")).left().row();
                add(new Label("Нужно: " + fmt(sensor.needed) + "/с")).left().row();

                float pct = sensor.capacity > 0 ? sensor.stored / sensor.capacity * 100f : 0f;
                add(new Label("Хранение: " + fmt(sensor.stored) + " / " + fmt(sensor.capacity)
                    + " (" + Math.round(pct) + "%)")).left().row();
            }

            add(new Label("")).row();
        }

        pack();
    }
}
