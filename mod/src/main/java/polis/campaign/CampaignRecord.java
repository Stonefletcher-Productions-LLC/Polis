package polis.campaign;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import polis.setup.TitlesMode;

/**
 * One campaign save as this PC holds it (SOS-64): the campaign, the save's number and kind (the same on every PC), and
 * this PC's own part: its slot, its vanilla save's file name and its world hash at the save's step. Stored as
 * {@code key=value} lines, the format version first; a format this mod doesn't know is refused, never guessed.
 *
 * @param lastReports the game save holds every playing human's last city report (SOSDET plan 0021); false for a record
 *        of an older version, whose save holds none. Every PC's save of one number was made in one session by the same
 *        builds, so the host's record answers for every PC
 */
public record CampaignRecord(Campaign campaign, int number, Kind kind, long time, int slot, String file, long worldHash,
        boolean lastReports, String handoff, List<MapMarker> markers) {

    /**
     * Raise whenever the text's keys or their meaning change; {@link #fromText} reads every version still around. 2: each
     * player's {@code removed} (SOS-65). 3: each player's {@code eliminated} (SOS-111). 4: each player's {@code frozen}
     * (SOS-194). 5: {@code lastReports}. 6: the campaign's {@code titles} (spec §5 Titles). 7: the campaign's {@code coop}
     * (spec §5 Co-op). 8: co-op only, so {@code coop} and the players' three flags are gone; a record of 1 to 7 is read
     * only when its {@code coop} is true (format 7), and every other one is refused as a game of separate cities.
     * 9: the city handoff note and permanent map markers, empty in older records.
     */
    public static final int FORMAT = 9;

    /** Save: the host's button, kept until deleted. Auto: an autosave, rotated. */
    public enum Kind {
        SAVE, AUTO
    }

    public CampaignRecord {
        handoff = HandoffNote.clean(handoff);
        markers = MapMarker.snapshot(markers);
        if (number < 1)
            throw new IllegalArgumentException("Polis: campaign save number " + number);
        if (file == null || file.isEmpty() || file.contains("/") || file.contains("\\"))
            throw new IllegalArgumentException("Polis: campaign save file '" + file + "'");
        boolean known = false;
        for (Campaign.Player p : campaign.players())
            known |= p.slot() == slot;
        if (!known)
            throw new IllegalArgumentException("Polis: a record of slot " + slot + ", which campaign " + campaign.name() + " doesn't have");
    }

    public CampaignRecord(Campaign campaign, int number, Kind kind, long time, int slot, String file, long worldHash,
            boolean lastReports) {
        this(campaign, number, kind, time, slot, file, worldHash, lastReports, "");
    }

    public CampaignRecord(Campaign campaign, int number, Kind kind, long time, int slot, String file, long worldHash,
            boolean lastReports, String handoff) {
        this(campaign, number, kind, time, slot, file, worldHash, lastReports, handoff, List.of());
    }

    /** This record's player: the one in its slot. */
    public Campaign.Player player() {
        for (Campaign.Player p : campaign.players())
            if (p.slot() == slot)
                return p;
        throw new IllegalStateException("Polis: no player in slot " + slot);
    }

    public String toText() {
        StringBuilder b = new StringBuilder();
        line(b, "format", FORMAT);
        line(b, "campaign", Long.toHexString(campaign.id()));
        line(b, "name", campaign.name());
        line(b, "seed", campaign.seed());
        line(b, "difficulty", campaign.difficulty());
        line(b, "titles", campaign.titles().name());
        line(b, "players", campaign.players().size());
        for (int i = 0; i < campaign.players().size(); i++) {
            Campaign.Player p = campaign.players().get(i);
            line(b, "player." + i + ".key", Long.toHexString(p.key()));
            line(b, "player." + i + ".name", p.name());
            line(b, "player." + i + ".slot", p.slot());
        }
        line(b, "number", number);
        line(b, "kind", kind.name());
        line(b, "time", time);
        line(b, "slot", slot);
        line(b, "file", file);
        line(b, "worldHash", Long.toHexString(worldHash));
        line(b, "lastReports", lastReports);
        line(b, "handoff", handoff);
        line(b, "markers", markers.size());
        for (int i = 0; i < markers.size(); i++) {
            MapMarker marker = markers.get(i);
            String key = "marker." + i + ".";
            line(b, key + "id", marker.id());
            line(b, key + "world", marker.world());
            line(b, key + "x", marker.x());
            line(b, key + "y", marker.y());
            line(b, key + "symbol", marker.symbol().name());
            line(b, key + "label", marker.label());
        }
        return b.toString();
    }

    private static void line(StringBuilder b, String key, Object value) {
        String v = String.valueOf(value);
        if (v.contains("\n") || v.contains("\r"))
            throw new IllegalArgumentException("Polis: campaign record value for " + key + " has a line break");
        b.append(key).append('=').append(v).append('\n');
    }

    /** Reads a record; throws {@link IllegalArgumentException} naming what is wrong. */
    public static CampaignRecord fromText(String text) {
        Map<String, String> v = new LinkedHashMap<>();
        for (String l : text.split("\r?\n")) {
            if (l.isEmpty())
                continue;
            int eq = l.indexOf('=');
            if (eq <= 0)
                throw new IllegalArgumentException("Polis: campaign record line without a key: '" + l + "'");
            v.put(l.substring(0, eq), l.substring(eq + 1));
        }
        int format = integer(v, "format");
        if (format < 1 || format > FORMAT)
            throw new IllegalArgumentException("Polis: campaign record of format " + format + "; this mod reads 1 to " + FORMAT);
        String name = text(v, "name");
        if (format < 7)
            throw new IllegalArgumentException("Polis: campaign " + name + " is from the separate-cities version, which this build"
                    + " doesn't play; its save and record are left as they are.");
        if (format == 7 && !bool(v, "coop"))
            throw new IllegalArgumentException("Polis: campaign " + name + " is from the separate-cities version, which this build"
                    + " doesn't play; its save and record are left as they are.");
        int n = integer(v, "players");
        List<Campaign.Player> players = new ArrayList<>(n);
        for (int i = 0; i < n; i++)
            players.add(new Campaign.Player(hex(v, "player." + i + ".key"), text(v, "player." + i + ".name"),
                    integer(v, "player." + i + ".slot")));
        TitlesMode titles = TitlesMode.byName(text(v, "titles"));
        if (titles == null)
            throw new IllegalArgumentException("Polis: campaign record of titles '" + v.get("titles") + "'");
        Campaign c = new Campaign(hex(v, "campaign"), name, integer(v, "seed"), text(v, "difficulty"), players, titles);
        Kind kind;
        try {
            kind = Kind.valueOf(text(v, "kind"));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Polis: campaign record of kind '" + v.get("kind") + "'", e);
        }
        return new CampaignRecord(c, integer(v, "number"), kind, longValue(v, "time"), integer(v, "slot"), text(v, "file"),
                hex(v, "worldHash"), format >= 5 && bool(v, "lastReports"), format >= 9 ? text(v, "handoff") : "",
                format >= 9 ? readMarkers(v) : List.of());
    }

    private static List<MapMarker> readMarkers(Map<String, String> v) {
        int count = integer(v, "markers");
        if (count < 0 || count > MapMarker.MAX_MARKERS)
            throw new IllegalArgumentException("Polis: campaign record with " + count + " map markers");
        List<MapMarker> markers = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String key = "marker." + i + ".";
            String name = text(v, key + "symbol");
            MapMarker.Symbol symbol;
            try {
                symbol = MapMarker.Symbol.valueOf(name);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Polis: campaign record with marker symbol '" + name + "'", e);
            }
            markers.add(new MapMarker(integer(v, key + "id"), bool(v, key + "world"), integer(v, key + "x"),
                    integer(v, key + "y"), symbol, text(v, key + "label")));
        }
        return markers;
    }

    private static String text(Map<String, String> v, String key) {
        String s = v.get(key);
        if (s == null)
            throw new IllegalArgumentException("Polis: campaign record without " + key);
        return s;
    }

    private static boolean bool(Map<String, String> v, String key) {
        String s = text(v, key);
        if (!s.equals("true") && !s.equals("false"))
            throw new IllegalArgumentException("Polis: campaign record's " + key + " isn't true or false: " + s);
        return s.equals("true");
    }

    private static int integer(Map<String, String> v, String key) {
        try {
            return Integer.parseInt(text(v, key));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Polis: campaign record's " + key + " isn't a number: " + v.get(key), e);
        }
    }

    private static long longValue(Map<String, String> v, String key) {
        try {
            return Long.parseLong(text(v, key));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Polis: campaign record's " + key + " isn't a number: " + v.get(key), e);
        }
    }

    private static long hex(Map<String, String> v, String key) {
        try {
            return Long.parseUnsignedLong(text(v, key), 16);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Polis: campaign record's " + key + " isn't hexadecimal: " + v.get(key), e);
        }
    }
}
