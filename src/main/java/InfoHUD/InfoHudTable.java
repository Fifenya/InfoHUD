package InfoHUD;

import arc.Core;
import arc.graphics.Color;
import arc.input.KeyCode;
import arc.math.Mathf;
import arc.scene.event.InputEvent;
import arc.scene.event.InputListener;
import arc.scene.event.Touchable;
import arc.scene.style.TextureRegionDrawable;
import arc.scene.ui.Image;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.util.Align;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.gen.Icon;
import mindustry.gen.Tex;
import mindustry.graphics.Pal;
import mindustry.type.Item;
import mindustry.ui.Styles;

public class InfoHudTable extends Table {
    private float updateTimer = 0f;
    public boolean editMode = false;
    private float dragParentX, dragParentY;
    private float dragStartX, dragStartY;

    public InfoHudTable() {
        setTransform(true);
        setOrigin(Align.topLeft);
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
        float scale = Mathf.clamp(Core.settings.getInt("infohud.scale", 100) / 100f, 0.5f, 2f);
        setScale(scale);
        setOrigin(Align.topLeft);

        float sx = Core.graphics.getWidth();
        float sy = Core.graphics.getHeight();
        float w = getWidth() * scale;
        float h = getHeight() * scale;
        float x = Core.settings.getInt("infohud.posX", 100);
        float y = Core.settings.getInt("infohud.posY", 100);

        float top = y + getHeight();
        float bottom = top - h;

        if (x + w > sx) x = sx - w;
        if (x < 0) x = 0;

        if (top > sy) {
            y -= (top - sy);
            top = sy;
            bottom = top - h;
        }
        if (bottom < 0) {
            y += -bottom;
        }

        setPosition(x, y);
    }

    private void checkWarning() {
        if (InfoHUDMod.warning == null) return;

        // Вне игры или на паузе тревога всегда выключена
        if (!Vars.state.isGame() || Vars.state.isPaused()) {
            InfoHUDMod.warning.setWarningActive(false);
            return;
        }

        boolean shouldWarn = false;
        float thresholdPct = Core.settings.getInt("infohud.lowBattery", 15) / 100f;

        for (InfoSensorBlock.InfoSensorBuild s : InfoSensorManager.activeUnique()) {
            if (s == null || !s.connected) continue;

            boolean lowCharge = s.capacity <= 0f || (s.stored / s.capacity) <= thresholdPct;
            boolean negative = s.balance < -0.01f;

            if (lowCharge && negative) {
                shouldWarn = true;
                break;
            }
        }

        InfoHUDMod.warning.setWarningActive(shouldWarn);
    }

    @Override
    public void act(float delta) {
        super.act(delta);

        InfoResourceManager.update(delta);
        checkWarning();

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

        int template = Core.settings.getInt("infohud.template", 0);

        if (editMode) {
            Label hint = new Label("✎ ПЕРЕТАЩИТЕ HUD");
            hint.setColor(Pal.accent);
            add(hint).left().padBottom(4).row();
        }

        var list = InfoSensorManager.activeUnique();

        if (list.size == 0) {
            add(new Label("Нет датчиков энергии")).left().row();
        } else {
            for (InfoSensorBlock.InfoSensorBuild sensor : list) {
                if (sensor == null || sensor.block == null) continue;

                String titleText = (sensor.customName != null && !sensor.customName.isEmpty())
                    ? sensor.customName
                    : "Датчик энергии";

                if (template == 2) {
                    Label title = new Label(titleText);
                    title.setColor(Color.orange);
                    add(title).left().row();
                } else {
                    Label title = new Label(titleText);
                    title.setColor(Color.orange);
                    add(title).left().padBottom(2).row();
                }

                if (!sensor.connected) {
                    add(new Label("Нет подключения к сети")).color(Color.scarlet).left().row();
                } else {
                    Color balColor = sensor.balance >= 0 ? Color.lime : Color.scarlet;
                    float pct = sensor.capacity > 0 ? sensor.stored / sensor.capacity * 100f : 0f;

                    if (template == 0) {
                        add(new Label("Баланс: " + (sensor.balance >= 0 ? "+" : "") + fmt(sensor.balance) + "/с"))
                            .color(balColor).left().row();
                        add(new Label("Произведено: " + fmt(sensor.produced) + "/с")).left().row();
                        add(new Label("Нужно: " + fmt(sensor.needed) + "/с")).left().row();
                        add(new Label("Хранение: " + fmt(sensor.stored) + " / " + fmt(sensor.capacity)
                            + " (" + Math.round(pct) + "%)")).left().row();
                    } else if (template == 1) {
                        add(new Label("Б:" + (sensor.balance >= 0 ? "+" : "") + fmt(sensor.balance) + "/с "
                            + "П:" + fmt(sensor.produced) + " Н:" + fmt(sensor.needed)))
                            .color(balColor).left().row();
                        add(new Label("Х:" + fmt(sensor.stored) + "/" + fmt(sensor.capacity)
                            + " (" + Math.round(pct) + "%)")).left().row();
                    } else {
                        Table row = new Table();
                        row.add(new Image(Icon.power)).size(22f).padRight(4f);
                        row.add(new Label((sensor.balance >= 0 ? "+" : "") + fmt(sensor.balance) + "/с"))
                            .color(balColor).padRight(8f);
                        row.add(new Label(fmt(sensor.stored) + "/" + fmt(sensor.capacity)
                            + " (" + Math.round(pct) + "%)")).color(Color.lightGray);
                        add(row).left().row();
                    }
                }

                add(new Label("")).row();
            }
        }

        if (Core.settings.getBool("infohud.showResources", true)) {
            var core = InfoResourceManager.getCore();
            if (core != null) {
                if (template != 2) {
                    add(new Label("Ресурсы (без прибавки / риск)")).color(Color.cyan).left().padTop(6).row();
                }

                int threshold = Core.settings.getInt("infohud.resourceThreshold", 100);
                int shown = 0;

                for (Item item : Vars.content.items()) {
                    int curr = core.items.get(item);
                    float rate = InfoResourceManager.rate(item);

                    boolean noGain = rate <= 0.01f;
                    boolean lowStock = curr <= threshold;
                    boolean draining = rate < -0.01f && curr > 0 && (curr / -rate) <= 60f;
                    boolean atRisk = lowStock || draining;
                    boolean active = curr > 0 || Math.abs(rate) > 0.01f;

                    if (!active || !(noGain || atRisk)) continue;

                    String rateStr = (rate >= 0 ? "+" : "") + trim(rate) + "/с";
                    Color col = atRisk ? Color.scarlet : Color.orange;

                    if (template == 2) {
                        Table row = new Table();
                        row.add(new Image(Icon.power)).size(22f).padRight(4f);
                        TextureRegionDrawable iconDrawable = item.fullIcon != null
                            ? new TextureRegionDrawable(item.fullIcon)
                            : new TextureRegionDrawable(item.uiIcon);
                        row.add(new Image(iconDrawable)).size(22f).padRight(4f);
                        row.add(new Label(fmt(curr) + " (" + rateStr + ")" + (atRisk ? " ⚠" : "")))
                            .color(col);
                        add(row).left().row();
                    } else {
                        String line = item.localizedName + ": " + fmt(curr) + " (" + rateStr + ")" + (atRisk ? " ⚠" : "");
                        add(new Label(line)).color(col).left().row();
                    }
                    shown++;
                }

                if (shown == 0) {
                    add(new Label("Все ресурсы в норме")).color(Color.lightGray).left().row();
                }
            }
        }

        pack();
        setOrigin(Align.topLeft);
    }
}
