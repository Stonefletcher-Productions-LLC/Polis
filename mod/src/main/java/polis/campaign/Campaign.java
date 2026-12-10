package polis.campaign;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

import polis.lobby.LobbySettings;
import polis.setup.TitlesMode;

/**
 * A campaign as every PC in it knows it (spec §11, SOS-64): the host sends it with every save order, and it goes into
 * every PC's records. The id is the first game's start id, so it is the same on every PC from the start. {@code titles}:
 * the lobby's titles setting (spec §5 Titles). Every campaign is co-op (spec §5 Co-op): every player plays the host's
 * one city and a player's slot is only their PC's number; it resumes from its host's save, with any players.
 */
public record Campaign(long id, String name, int seed, String difficulty, List<Player> players, TitlesMode titles) {

    /** Longest campaign name, in characters. */
    public static final int MAX_NAME = 48;

    /** A player of the campaign: the key its PC sends in its hello, its name, and its human's slot, its PC's number. */
    public record Player(long key, String name, int slot) {
        public Player {
            if (name == null || name.isEmpty())
                throw new IllegalArgumentException("Polis: a campaign player without a name (slot " + slot + ")");
            if (slot < 0)
                throw new IllegalArgumentException("Polis: campaign player " + name + " in slot " + slot);
        }
    }

    public Campaign {
        if (name == null || name.isEmpty() || name.length() > MAX_NAME)
            throw new IllegalArgumentException("Polis: campaign name '" + name + "'");
        if (difficulty == null || difficulty.isEmpty())
            throw new IllegalArgumentException("Polis: campaign " + name + " has no difficulty");
        players = List.copyOf(players);
        if (titles == null)
            throw new IllegalArgumentException("Polis: campaign " + name + " without a titles setting");
        if (players.size() < LobbySettings.MIN_PLAYERS)
            throw new IllegalArgumentException("Polis: campaign " + name + " with " + players.size() + " players");
        // every human slot is listed once, and so is every key
        for (int i = 0; i < players.size(); i++)
            for (int j = i + 1; j < players.size(); j++) {
                Player a = players.get(i);
                Player b = players.get(j);
                if (a.slot() == b.slot() || a.key() == b.key())
                    throw new IllegalArgumentException("Polis: campaign " + name + " has two players with one key or slot: "
                            + a + ", " + b);
            }
    }

    /** A campaign with no titles: one from before the setting (spec §5 Titles). */
    public Campaign(long id, String name, int seed, String difficulty, List<Player> players) {
        this(id, name, seed, difficulty, players, TitlesMode.NONE);
    }

    /** The player whose PC sends {@code key}, or null. */
    public Player player(long key) {
        for (Player p : players)
            if (p.key() == key)
                return p;
        return null;
    }

    /**
     * This campaign with a player who joined its running game as PC {@code slot}: a player of the campaign with
     * {@code key} comes back as that PC under {@code name}, anyone else is added.
     */
    public Campaign coopJoining(long key, String name, int slot) {
        List<Player> now = new ArrayList<>(players.size() + 1);
        boolean known = false;
        for (Player p : players) {
            boolean them = p.key() == key && !known;
            known |= them;
            now.add(them ? new Player(key, name, slot) : p);
        }
        if (!known) {
            if (players.size() >= LobbySettings.MAX_PLAYERS)
                throw new IllegalStateException("Polis: campaign " + this.name + " has no room for another player");
            now.add(new Player(key, name, slot));
        }
        return new Campaign(id, this.name, seed, difficulty, now, titles);
    }

    /** The player in {@code slot}, or null. */
    public Player inSlot(int slot) {
        for (Player p : players)
            if (p.slot() == slot)
                return p;
        return null;
    }

    /** A first game's campaign id, as its start id: the first 8 bytes of the world save's SHA-256, the same on every PC. */
    public static long idOf(byte[] worldSave) {
        try {
            return ByteBuffer.wrap(MessageDigest.getInstance("SHA-256").digest(worldSave)).getLong();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Polis: no SHA-256 in this Java", e);
        }
    }

    /** A co-op campaign's name from the game save it starts from (spec §5 Co-op), cut to {@link #MAX_NAME}. */
    public static String nameOfSave(String save) {
        return save.length() > MAX_NAME ? save.substring(0, MAX_NAME) : save;
    }

    /**
     * The seed of a session that starts from a game save (spec §5 Co-op), the engine's simulation stream and the load's:
     * from the save's bytes, so the same on every PC.
     */
    public static int seedOf(byte[] save) {
        return (int) idOf(save);
    }

    /** A campaign name from the first host's player name, cut to {@link #MAX_NAME}. */
    public static String nameFor(String hostName) {
        String n = hostName + "'s campaign";
        return n.length() > MAX_NAME ? n.substring(0, MAX_NAME) : n;
    }
}
