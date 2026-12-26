package InfoHUD;

import arc.util.Log;
import arc.util.Time;
import arc.struct.IntMap;
import mindustry.Vars;
import mindustry.game.Team;
import mindustry.gen.Call;
import mindustry.gen.Groups;
import mindustry.gen.Player;
import mindustry.type.Item;

/** Мультиплеер: замеры делает хост и раз в секунду рассылает игрокам данные их команды. */
public class InfoNet {
    private static final String PACKET = "infohud-data";
    /** Сколько миллисекунд данные хоста считаются свежими. */
    private static final long TIMEOUT = 4000;

    private static float sendTimer = 0f;

    // то, что клиент получил от хоста
    private static float[] rates = new float[0];
    private static boolean[] seen = new boolean[0];
    private static final IntMap<float[]> sensors = new IntMap<>();
    private static long received = 0;

    public static void init() {
        if (!Vars.headless) Vars.netClient.addPacketHandler(PACKET, InfoNet::receive);
    }

    public static void reset() {
        received = 0;
        sendTimer = 0f;
        rates = new float[0];
        seen = new boolean[0];
        sensors.clear();
    }

    /** Мы клиент и хост недавно прислал данные. */
    public static boolean fresh() {
        return received != 0 && Vars.net.client() && Time.timeSinceMillis(received) < TIMEOUT;
    }

    static float rate(int id) {
        return id < rates.length ? rates[id] : 0f;
    }

    static boolean seen(int id) {
        return id < seen.length && seen[id];
    }

    /** balance, produced, needed, stored, capacity, negativeTime, connected; null, если данных нет. */
    static float[] sensor(int pos) {
        return fresh() ? sensors.get(pos) : null;
    }

    // --- хост ---

    public static void hostUpdate() {
        if (!Vars.net.server() || !Vars.state.isGame() || Vars.state.isPaused()) return;

        for (var data : Vars.state.teams.getActive()) {
            if (data.hasCore()) InfoResourceManager.tracker(data.team).update(data.core());
        }

        sendTimer += Time.delta / 60f;
        if (sendTimer < 1f) return;
        sendTimer = 0f;

        IntMap<String> messages = new IntMap<>();
        for (Player player : Groups.player) {
            if (player.con == null) continue; // сам хост
            Team team = player.team();
            String message = messages.get(team.id);
            if (message == null) messages.put(team.id, message = write(team));
            Call.clientPacketReliable(player.con, PACKET, message);
        }
    }

    /** Формат: команда;r,id,скорость,был;s,позиция,7 чисел;... */
    private static String write(Team team) {
        StringBuilder out = new StringBuilder().append(team.id);

        InfoTracker tracker = InfoResourceManager.tracker(team);
        if (tracker.ready()) {
            for (Item item : Vars.content.items()) {
                if (!tracker.seen(item.id) && tracker.rate(item.id) == 0f) continue;
                out.append(";r,").append(item.id).append(',').append(tracker.rate(item.id))
                    .append(',').append(tracker.seen(item.id) ? 1 : 0);
            }
        }

        for (InfoSensorBlock.InfoSensorBuild s : InfoSensorManager.sensors) {
            if (s.team != team || !s.isValid()) continue;
            out.append(";s,").append(s.pos())
                .append(',').append(s.balance).append(',').append(s.produced)
                .append(',').append(s.needed).append(',').append(s.stored)
                .append(',').append(s.capacity).append(',').append(s.negativeTime)
                .append(',').append(s.connected ? 1 : 0);
        }
        return out.toString();
    }

    // --- клиент ---

    private static void receive(String message) {
        if (Vars.player == null) return;
        try {
            String[] records = message.split(";");
            if (Integer.parseInt(records[0]) != Vars.player.team().id) return;

            int size = Vars.content.items().size;
            float[] newRates = new float[size];
            boolean[] newSeen = new boolean[size];
            sensors.clear();

            for (int i = 1; i < records.length; i++) {
                String[] f = records[i].split(",");
                if (f[0].equals("r")) {
                    int id = Integer.parseInt(f[1]);
                    if (id < 0 || id >= size) continue;
                    newRates[id] = Float.parseFloat(f[2]);
                    newSeen[id] = f[3].equals("1");
                } else if (f[0].equals("s")) {
                    float[] values = new float[7];
                    for (int j = 0; j < values.length; j++) values[j] = Float.parseFloat(f[j + 2]);
                    sensors.put(Integer.parseInt(f[1]), values);
                }
            }
            rates = newRates;
            seen = newSeen;
            received = Time.millis();
        } catch (RuntimeException e) {
            Log.warn("[InfoHUD] Непонятные данные от хоста: @", e.toString());
        }
    }
}
