package polis.campaign;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** A campaign annotation at a tile on the shared city or world map. */
public record MapMarker(int id, boolean world, int x, int y, Symbol symbol, String label) {

    public static final int MAX_LABEL = 48;
    public static final int MAX_MARKERS = 12;

    public enum Symbol {
        FLAG, FOOD, BUILD, DEFEND, RESOURCE, ALERT
    }

    public MapMarker {
        if (id < 0 || x < 0 || y < 0)
            throw new IllegalArgumentException("Polis: marker " + id + " at " + x + ", " + y);
        Objects.requireNonNull(symbol, "Polis: marker symbol");
        label = HandoffNote.clean(label);
        if (label.length() > MAX_LABEL)
            label = label.substring(0, MAX_LABEL).stripTrailing();
    }

    /** Validates persisted or host-supplied markers. Zero is reserved for a request to add a marker. */
    public static List<MapMarker> snapshot(List<MapMarker> markers) {
        List<MapMarker> copy = List.copyOf(markers);
        if (copy.size() > MAX_MARKERS)
            throw new IllegalArgumentException("Polis: " + copy.size() + " saved markers");
        Set<Integer> ids = new HashSet<>();
        for (MapMarker marker : copy)
            if (marker.id == 0 || !ids.add(marker.id))
                throw new IllegalArgumentException("Polis: invalid saved marker ID " + marker.id);
        return copy;
    }
}
