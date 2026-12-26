package InfoHUD;

import arc.Core;
import arc.struct.ObjectMap;
import arc.util.Time;
import mindustry.Vars;
import mindustry.game.Team;
import mindustry.type.Item;
import mindustry.type.Planet;
import mindustry.world.blocks.storage.CoreBlock.CoreBuild;

public class InfoResourceManager {
    /** По трекеру на команду: хост считает для всех, клиент только для своей. */
    private static final ObjectMap<Team, InfoTracker> trackers = new ObjectMap<>();

    /**
     * Игровое время в секундах по тому же Time.delta, по которому работают конвейеры.
     * state.tick не годится: при сильной просадке FPS он уходит вперёд.
     */
    static double clock = 0;

    /** Вызывается один раз за кадр. */
    public static void advanceClock() {
        if (Vars.state.isGame() && !Vars.state.isPaused()) clock += Time.delta / 60.0;
    }

    public static void reset() {
        trackers.clear();
        InfoNet.reset();
    }

    public static InfoTracker tracker(Team team) {
        return trackers.get(team, InfoTracker::new);
    }

    /** Замер своей команды, каждый кадр. На клиенте служит запасным, если хост молчит. */
    public static void update() {
        CoreBuild core = getCore();
        if (core != null) tracker(core.team).update(core);
    }

    private static InfoTracker local() {
        return Vars.player == null ? null : trackers.get(Vars.player.team());
    }

    /** true, когда скорости можно доверять. */
    public static boolean ready() {
        if (InfoNet.fresh()) return true;
        InfoTracker t = local();
        return t != null && t.ready();
    }

    public static CoreBuild getCore() {
        if (Vars.state == null || Vars.player == null) return null;
        var data = Vars.state.teams.get(Vars.player.team());
        if (data == null) return null;
        return data.core();
    }

    public static float rate(Item item) {
        if (item == null) return 0f;
        if (InfoNet.fresh()) return InfoNet.rate(item.id);
        InfoTracker t = local();
        return t == null ? 0f : t.rate(item.id);
    }

    private static boolean seen(Item item) {
        InfoTracker t = local();
        return (t != null && t.seen(item.id)) || (InfoNet.fresh() && InfoNet.seen(item.id));
    }

    /** Ресурсы текущей планеты и всё, что уже побывало в ядре. */
    public static boolean listed(Item item) {
        if (seen(item)) return true;
        Planet planet = Vars.state.getPlanet();
        return !item.isHidden() && item.isOnPlanet(planet);
    }

    public static InfoLogic.Level level(CoreBuild core, Item item) {
        // при бесконечных ресурсах (песочница) следить не за чем
        if (Vars.state.rules.infiniteResources || core.team.rules().infiniteResources) {
            return InfoLogic.Level.GREEN;
        }
        return InfoLogic.level(core.items.get(item), rate(item),
            Core.settings.getInt("infohud.resourceThreshold", 100),
            core.storageCapacity, seen(item));
    }
}
