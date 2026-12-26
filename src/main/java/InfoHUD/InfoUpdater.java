package InfoHUD;

import arc.Core;
import arc.files.Fi;
import arc.scene.event.Touchable;
import arc.scene.ui.layout.Table;
import arc.util.Http;
import arc.util.Log;
import arc.util.Timer;
import arc.util.serialization.Jval;
import mindustry.Vars;
import mindustry.ui.Styles;

/** Проверка релизов на GitHub и установка новой версии из игры. */
public class InfoUpdater {
    public static String apiUrl = "https://api.github.com/repos/Fifenya/InfoHUD/releases/latest";
    private static final String ASSET = "InfoHUD.jar";
    /** Сколько секунд уведомление висит на экране во время игры. */
    private static final float NOTICE_TIME = 20f;

    private static String latest, downloadUrl;
    private static long size;
    private static boolean downloading = false, installed = false, dismissed = false;
    private static float shown = 0f;

    public static void init() {
        Table root = new Table();
        root.setFillParent(true);
        root.top().right();
        root.touchable = Touchable.childrenOnly;

        Table box = new Table();
        box.background(Styles.black6);
        box.margin(8f);
        box.label(() -> "Info HUD: вышла " + latest).colspan(2).padBottom(4f).row();
        box.button("Обновить", () -> {
            dismissed = true;
            install();
        }).size(130f, 40f);
        box.button("Позже", () -> dismissed = true).size(110f, 40f).padLeft(4f);
        box.update(() -> {
            if (!Vars.state.isPaused()) shown += Core.graphics.getDeltaTime();
        });
        root.add(box).padTop(170f).padRight(4f); // под миникартой

        root.visibility = () -> latest != null && !dismissed && !installed
            && shown < NOTICE_TIME && Vars.state.isGame();
        root.visible = false;
        Vars.ui.hudGroup.addChild(root);

        if (autoCheck()) check(false);
        // долгая игровая сессия: раз в 2 часа смотрим ещё раз
        Timer.schedule(() -> {
            if (autoCheck() && latest == null) check(false);
        }, 7200f, 7200f);
    }

    private static boolean autoCheck() {
        return Core.settings.getBool("infohud.checkUpdates", true);
    }

    private static String currentVersion() {
        return Vars.mods.getMod(InfoHUDMod.class).meta.version;
    }

    /** @param manual по кнопке из настроек: тогда сообщаем любой результат */
    public static void check(boolean manual) {
        if (installed) {
            if (manual) Vars.ui.showInfo("Обновление уже установлено. Перезапустите игру.");
            return;
        }
        Http.get(apiUrl)
            .timeout(10000)
            .header("Accept", "application/vnd.github+json")
            .error(e -> {
                Log.warn("[InfoHUD] Проверка обновлений не удалась: @", e.toString());
                if (manual) Core.app.post(() -> Vars.ui.showInfo("Не удалось проверить обновления"));
            })
            .submit(response -> {
                Jval release = Jval.read(response.getResultAsString());
                String tag = release.getString("tag_name", "");
                String url = null;
                long bytes = 0;
                if (release.has("assets")) {
                    for (Jval asset : release.get("assets").asArray()) {
                        if (ASSET.equals(asset.getString("name", ""))) {
                            url = asset.getString("browser_download_url", null);
                            bytes = asset.getLong("size", 0);
                        }
                    }
                }
                String foundUrl = url;
                long foundSize = bytes;
                Core.app.post(() -> found(tag, foundUrl, foundSize, manual));
            });
    }

    private static void found(String tag, String url, long bytes, boolean manual) {
        if (url == null || !InfoLogic.isNewer(tag, currentVersion())) {
            if (manual) Vars.ui.showInfo("Установлена последняя версия: " + currentVersion());
            return;
        }
        if (!tag.equals(latest)) {
            dismissed = false;
            shown = 0f;
        }
        latest = tag;
        downloadUrl = url;
        size = bytes;
        if (manual) {
            Vars.ui.showConfirm("Обновление Info HUD", "Доступна версия " + tag + ". Скачать и установить?",
                InfoUpdater::install);
        }
    }

    private static void install() {
        if (downloading || installed || downloadUrl == null) return;
        downloading = true;
        Vars.ui.showInfoToast("Скачивание Info HUD " + latest + "...", 3f);

        Http.get(downloadUrl)
            .timeout(60000)
            .error(InfoUpdater::failed)
            .submit(response -> {
                byte[] data = response.getResult();
                Core.app.post(() -> {
                    try {
                        if (size > 0 && data.length != size) {
                            throw new java.io.IOException("файл скачан не полностью");
                        }
                        Fi file = Vars.tmpDirectory.child(ASSET);
                        file.writeBytes(data);
                        // тот же путь, что и у встроенного импорта модов: старая версия заменяется
                        Vars.mods.importMod(file);
                        file.delete();
                        installed = true;
                        downloading = false;
                        Vars.ui.showInfo("Info HUD " + latest + " установлен.\nПерезапустите игру, чтобы он заработал.");
                    } catch (Throwable t) {
                        failed(t);
                    }
                });
            });
    }

    private static void failed(Throwable t) {
        Log.err("[InfoHUD] Обновление не установилось", t);
        Core.app.post(() -> {
            downloading = false;
            Vars.ui.showInfo("Не удалось обновить Info HUD.\nПопробуйте позже из настроек мода.");
        });
    }
}
