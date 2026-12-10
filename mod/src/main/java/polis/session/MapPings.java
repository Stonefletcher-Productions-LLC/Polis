package polis.session;

import java.util.List;

import polis.lobby.LobbyPlayer;
import polis.lobby.LobbySettings;

/** Short-lived, UI-only tile markers. The most recently received marker is last. */
public final class MapPings {

    public static final int MAX_LABEL = 48;
    static final long LIFETIME_NANOS = 15_000_000_000L;
    private static final long SEND_INTERVAL_NANOS = 350_000_000L;

    public record Ping(int playerId, boolean world, int x, int y, String label, long nanos) {}

    private final Ping[] pings = new Ping[LobbySettings.MAX_PLAYERS];
    private int count;
    private int worldWidth;
    private int worldHeight;
    private int cityWidth;
    private int cityHeight;

    /** The two maps' tile sizes, supplied by the game view once the maps are loaded. */
    public void bounds(int worldWidth, int worldHeight, int cityWidth, int cityHeight) {
        this.worldWidth = worldWidth;
        this.worldHeight = worldHeight;
        this.cityWidth = cityWidth;
        this.cityHeight = cityHeight;
    }

    boolean contains(boolean world, int x, int y) {
        return x >= 0 && y >= 0 && x < (world ? worldWidth : cityWidth) && y < (world ? worldHeight : cityHeight);
    }

    /** Checks a player's request on the host before recording and broadcasting it. */
    boolean accept(int playerId, boolean world, int x, int y, String label, long nanos) {
        int index = indexOf(playerId);
        if (index >= 0 && nanos - pings[index].nanos() < SEND_INTERVAL_NANOS)
            return false;
        return set(playerId, world, x, y, label, nanos);
    }

    /** Applies an authoritative ping, using the local receipt time for expiration. */
    boolean set(int playerId, boolean world, int x, int y, String label, long nanos) {
        if (!contains(world, x, y))
            return false;
        expire(nanos);
        removePlayer(playerId);
        if (count == pings.length)
            return false;
        pings[count++] = new Ping(playerId, world, x, y, cleanLabel(label), nanos);
        return true;
    }

    /** A label occupies one line and contains at most {@link #MAX_LABEL} UTF-16 units. */
    public static String cleanLabel(String text) {
        String clean = Chat.clean(text);
        return clean.length() <= MAX_LABEL ? clean : clean.substring(0, MAX_LABEL).stripTrailing();
    }

    void removePlayer(int playerId) {
        int index = indexOf(playerId);
        if (index >= 0)
            removeAt(index);
    }

    void retain(List<LobbyPlayer> players) {
        for (int i = count - 1; i >= 0; i--) {
            boolean present = false;
            for (int p = 0; p < players.size(); p++)
                present |= players.get(p).id() == pings[i].playerId();
            if (!present)
                removeAt(i);
        }
    }

    public void expire(long nanos) {
        while (count > 0 && nanos - pings[0].nanos() >= LIFETIME_NANOS)
            removeAt(0);
    }

    public int count() {
        return count;
    }

    public Ping get(int index) {
        return pings[index];
    }

    public Ping latest() {
        return count == 0 ? null : pings[count - 1];
    }

    private int indexOf(int playerId) {
        for (int i = 0; i < count; i++)
            if (pings[i].playerId() == playerId)
                return i;
        return -1;
    }

    private void removeAt(int index) {
        System.arraycopy(pings, index + 1, pings, index, --count - index);
        pings[count] = null;
    }
}
