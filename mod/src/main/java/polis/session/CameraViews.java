package polis.session;

import java.util.List;

import polis.lobby.LobbyPlayer;
import polis.lobby.LobbySettings;

/** Temporary city/world camera views for co-op. The game thread owns both sampling and receipt. */
public final class CameraViews {

    private static final long MOVE_INTERVAL = 100_000_000L;
    private static final long REFRESH_INTERVAL = 1_000_000_000L;
    private static final long EXPIRES_AFTER = 3_000_000_000L;
    private static final int MAX_CENTER = 1 << 20;
    private static final int MAX_ZOOM = 3;

    public enum Place {
        OFF, CITY, WORLD
    }

    public record View(Place place, int x, int y, int zoom) {
        public static final View OFF = new View(Place.OFF, 0, 0, 0);

        public View {
            if (place == null || x < -MAX_CENTER || x > MAX_CENTER || y < -MAX_CENTER || y > MAX_CENTER
                    || zoom < 0 || zoom > MAX_ZOOM || place == Place.OFF && (x != 0 || y != 0 || zoom != 0))
                throw new IllegalArgumentException("Polis: invalid camera " + place + " at " + x + ", " + y + " zoom " + zoom);
        }
    }

    private final int[] ids = new int[LobbySettings.MAX_PLAYERS];
    private final View[] views = new View[ids.length];
    private final long[] heardAt = new long[ids.length];
    private int count;
    private View sent = View.OFF;
    private long sentAt;

    /** A view to send now, or null between samples. A stationary view is refreshed for late joiners. */
    View outgoing(Place place, int x, int y, int zoom, long nanos) {
        long elapsed = nanos - sentAt;
        if (sent.place() == place) {
            if (place == Place.OFF || elapsed < MOVE_INTERVAL)
                return null;
            if (x == sent.x() && y == sent.y() && zoom == sent.zoom() && elapsed < REFRESH_INTERVAL)
                return null;
        }
        sent = place == Place.OFF ? View.OFF : new View(place, x, y, zoom);
        sentAt = nanos;
        return sent;
    }

    void received(int playerId, View view, long nanos) {
        int i = indexOf(playerId);
        if (view.place() == Place.OFF) {
            if (i >= 0)
                removeAt(i);
            return;
        }
        if (i < 0) {
            if (count == ids.length)
                throw new IllegalStateException("Polis: too many player cameras");
            i = count++;
            ids[i] = playerId;
        }
        views[i] = view;
        heardAt[i] = nanos;
    }

    void removePlayer(int playerId) {
        int i = indexOf(playerId);
        if (i >= 0)
            removeAt(i);
    }

    void retain(List<LobbyPlayer> players) {
        for (int i = count - 1; i >= 0; i--) {
            boolean present = false;
            for (LobbyPlayer player : players)
                present |= player.id() == ids[i];
            if (!present)
                removeAt(i);
        }
    }

    public View of(int playerId, long nanos) {
        int i = indexOf(playerId);
        return i < 0 || nanos - heardAt[i] >= EXPIRES_AFTER ? View.OFF : views[i];
    }

    private int indexOf(int playerId) {
        for (int i = 0; i < count; i++)
            if (ids[i] == playerId)
                return i;
        return -1;
    }

    private void removeAt(int i) {
        count--;
        ids[i] = ids[count];
        views[i] = views[count];
        heardAt[i] = heardAt[count];
        views[count] = null;
    }
}
