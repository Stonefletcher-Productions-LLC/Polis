package polis.game;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import game.GAME;
import game.faction.FACTIONS;
import game.faction.FBanner;
import game.faction.player.PTitles;
import game.faction.player.Player;
import game.save.SaveFile;
import init.paths.PATHS;
import init.race.RACES;
import settlement.main.SETT;
import settlement.stats.POP;
import snake2d.LOG;
import sosdet.Engine;
import sosdet.HumanStart;
import sosdet.SaveWrite;
import polis.campaign.Campaign;
import polis.setup.FactionPick;
import polis.setup.FactionWorld;
import polis.setup.TitlesMode;
import view.main.VIEW;
import world.WORLD;

/**
 * Polis: the factions step's game and engine calls (setup-factions-step.md §5): this PC's picks as the game holds
 * them, the engine's location rule, the host's world build and save, and on every PC the load's engine session, its
 * own city and the world hash. Each PC changes only its own {@code FACTIONS.player()} with vanilla's race buttons and
 * Customize Faction section; this reads them back. Game thread only.
 */
public final class WorldSetupAdapter implements FactionWorld {

    /** The save's name in its temporary folder; the game adds its own file ending. */
    private static final String SAVE_NAME = "world";

    /** The engine session's AI log start and seed, as {@link #beginSession} set them: a PC joining it needs both (co-op). */
    private long sessionStartId;
    private int sessionSeed;

    /** The AI log's start ID of this PC's engine session, which every PC of it shares. */
    public long sessionStartId() {
        return sessionStartId;
    }

    /** The seed this PC's engine session began with (its load seed comes from it), which every PC of it shares. */
    public int sessionSeed() {
        return sessionSeed;
    }

    /**
     * A living world's settling (owner, 2026-11-26): this PC's player takes on this PC's own picks (race, faction name,
     * ruler name, banner and titles), so the race screen and Customize Faction start from them and {@link #pick} reads
     * them back. On a joining PC the loaded world's player is the host's stand-in; the host's carved world replaces it.
     */
    public void wear(FactionPick pick) {
        Player p = FACTIONS.player();
        for (int i = 0; i < RACES.all().size(); i++)
            if (RACES.all().get(i).key.equals(pick.race()))
                p.setRace(RACES.all().get(i));
        p.name.clear().add(pick.name());
        p.rulerName.clear().add(pick.ruler());
        Engine.loadBanner(pick.banner(), p.banner());
        selectTitles(pick.titles());
    }

    /** A hot-join's pick on the host's snapshot: this PC's player starts with no titles, not the host's (spec §5 Titles). */
    public void dropTitles() {
        selectTitles(new int[0]);
    }

    /** This PC's player holds {@code held} (title indices) and no other title. */
    private static void selectTitles(int[] held) {
        PTitles titles = FACTIONS.player().titles;
        for (int i = 0; i < titles.all().size(); i++) {
            boolean on = false;
            for (int t : held)
                on |= t == i;
            titles.all().get(i).select(on);
        }
    }

    /** A player's banner from their picks, loaded into {@code into} for drawing (the setup's spots). */
    public void loadBanner(byte[] banner, FBanner into) {
        Engine.loadBanner(banner, into);
    }

    /**
     * This PC's picks as the game holds them: race, faction name, ruler name (SOS-98), banner and titles, at world tile
     * {@code x, y} (or {@link FactionPick#NONE} twice). Null while the faction has no name: a pick needs one.
     */
    public FactionPick pick(int x, int y) {
        Player p = FACTIONS.player();
        String name = p.name.toString();
        if (name.isBlank())
            return null;
        return new FactionPick(p.race().key, name, p.rulerName.toString(), Engine.bannerBytes(), x, y, heldTitles(p.titles),
                heldTitleRaces(p.titles));
    }

    /** The titles this PC's player picked, by index, at most vanilla's 5 (spec §5 Titles). */
    private static int[] heldTitles(PTitles titles) {
        int n = 0;
        int[] held = new int[TitlesMode.MAX_TITLES];
        for (int i = 0; i < titles.all().size() && n < held.length; i++)
            if (titles.all().get(i).selected())
                held[n++] = i;
        return java.util.Arrays.copyOf(held, n);
    }

    /** For each of {@link #heldTitles}, the races this PC's profile earned it with. */
    private static int[] heldTitleRaces(PTitles titles) {
        int[] held = heldTitles(titles);
        int[] all = Engine.titleRaces();
        int[] races = new int[held.length];
        for (int i = 0; i < held.length; i++)
            races[i] = Math.min(all[held[i]], FactionPick.MAX_TITLE_VALUE);
        return races;
    }

    /**
     * A hot-join newcomer's picks with the titles the campaign's setting gives them (spec §5 Titles): on the host, in
     * Host-Titles mode, the host's own titles as this world holds them.
     */
    public FactionPick newcomerTitles(TitlesMode mode, FactionPick pick) {
        if (mode != TitlesMode.HOST)
            return mode.apply(pick, pick);
        int host = FACTIONS.player().index();
        return mode.apply(pick, pick.withTitles(heldTitles(host), heldTitleRaces(host)));
    }

    /** The titles the human in {@code slot} holds in this world, as title indices. */
    public int[] heldTitles(int slot) {
        return Engine.heldTitles(slot);
    }

    /** For each of {@link #heldTitles(int)}, the races it counts in this world. */
    public int[] heldTitleRaces(int slot) {
        return Engine.heldTitleRaces(slot);
    }

    @Override
    public String locationProblem(int x, int y, int[] otherX, int[] otherY) {
        if (x < 0 || y < 0 || x >= WORLD.TWIDTH() || y >= WORLD.THEIGHT())
            return "outside the map";
        return Engine.locationProblem(x, y, otherX, otherY);
    }

    /**
     * The engine builds the world as vanilla's capital and finish stages do, with every human's capital (SOSDET SOS-55),
     * the humans in slots 0 to N-1. The lobby's difficulty goes on every human's Player: with the engine, a difficulty
     * booster counts only for its own Player (SOSDET patch 15). The game saves to a temporary folder; the bytes are the
     * save as the game wrote it, already compressed.
     */
    @Override
    public byte[] buildWorld(List<FactionPick> humans, String difficulty) {
        if (Engine.active())
            throw new IllegalStateException("Polis: the world is built before any engine session");
        HumanStart[] starts = starts(humans);
        // The generator, to come back to: the build opens the host's city (its finish stage generates it), and the
        // save below needs the world view; the generator's factions screen pumps the session (two-PC tests T2, T3).
        VIEW.ViewSubSimple generator = VIEW.current();
        Engine.buildWorld(starts);
        setModes(starts.length, difficulty);
        try {
            return saveWorld(humans.size() + " humans");
        } finally {
            generator.activate();
        }
    }


    private static HumanStart[] starts(List<FactionPick> humans) {
        HumanStart[] starts = new HumanStart[humans.size()];
        for (int i = 0; i < starts.length; i++)
            starts[i] = start(humans.get(i));
        return starts;
    }

    private static HumanStart start(FactionPick p) {
        return new HumanStart(p.race(), p.name(), p.ruler(), p.banner(), p.x(), p.y(), p.titles(), p.titleRaces());
    }

    /**
     * The lobby's difficulty on every human's Player: with the engine, a difficulty booster counts only for its own Player
     * (SOSDET patch 15).
     */
    private static void setModes(int humans, String difficulty) {
        for (int slot = 0; slot < humans; slot++) {
            if (!(FACTIONS.getByIndex(slot) instanceof Player p))
                throw new IllegalStateException("Polis: slot " + slot + " isn't a human after the world build: " + FACTIONS.getByIndex(slot));
            p.bonusesCustom.setMode(difficulty);
        }
    }

    /**
     * Saves the world as vanilla's StageFinish does before its save: the save records the current view, and the
     * generator's isn't one, so a save taken in it would load into a new world generator (VIEW.setFirstView). The game
     * saves to a temporary folder; the bytes are the save as the game wrote it, already compressed.
     */
    private static byte[] saveWorld(String what) {
        WORLD.FOW().toggled.set(true);
        VIEW.world().activate();
        Path dir = null;
        try {
            dir = Files.createTempDirectory("polis-world");
            Path file = GAME.saver().save(dir, SAVE_NAME, true);
            if (file == null)
                throw new IllegalStateException("Polis: the game couldn't save the new world in " + dir);
            byte[] save = Files.readAllBytes(file);
            LOG.ln("Polis: the new world (" + what + ") saved: " + save.length + " bytes");
            return save;
        } catch (IOException e) {
            throw new UncheckedIOException("Polis: saving the new world failed", e);
        } finally {
            deleteTree(dir);
        }
    }

    /** Writes the host's save to a temporary file for the game's loader; {@link #deleteSaveFile} removes it after. */
    public Path saveFile(byte[] save) {
        try {
            Path file = Files.createTempFile("polis-world", ".save");
            Files.write(file, save);
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException("Polis: can't write the host's world for loading", e);
        }
    }

    public void deleteSaveFile(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            LOG.err("Polis: can't delete the temporary world " + file + ": " + e);
        }
    }

    /**
     * The engine session the setup's load runs in, before the load (as SOSDET's rig starts an own-city run): the host
     * runs the AI general, the others follow its log; this PC's number is its slot; only the world is lockstep. The
     * load draws from the simulation stream seeded with {@code seed}, so every PC loads the same world. The session
     * holds at step 0 until the game starts. In co-op (spec §5 Co-op) every PC runs the same city too: no own-city
     * mode, and a battle runs on every PC.
     */
    public void beginSession(boolean host, int pc, long startId, int seed, boolean coop) {
        if (Engine.active())
            throw new IllegalStateException("Polis: an engine session is already running at the setup's load");
        sessionStartId = startId;
        sessionSeed = seed;
        Engine.begin();
        if (host)
            Engine.aiHost(startId);
        else
            Engine.aiPeer(startId);
        Engine.localPc(pc);
        if (!coop) {
            Engine.ownCity();
            Engine.localBattles(true); // a battle against NPCs runs on its player's PC, the world running on (spec §8)
        }
        Engine.workFolder(DataFolders.layout().engine()); // the battle and view saves stay out of the player's saves (SOS-155)
        Engine.armLoadSeed(loadSeed(seed));
    }

    /**
     * Saves this PC's game into the mod's saves folder as {@code name} with vanilla's time stamp (spec §11, Save and
     * exit at a world desync; SOS-155): the world and this PC's city. The game's state is taken now and its file is
     * compressed and written on the engine's writer thread (SOSDET Engine.saveGameInBackground): the game runs on at
     * once, and the file is there once the write is done without a failure (playtest 2026-11-29, N5).
     */
    public SaveWrite saveGameInBackground(String name) {
        Path dir = DataFolders.layout().saves();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Polis: can't make the saves folder " + dir, e);
        }
        return Engine.saveGameInBackground(dir.resolve(SaveFile.stamp(name) + PATHS.local().save().fileEnding()));
    }

    /** A campaign save by its file name, as {@link #saveGameInBackground} names it (SOS-64): the mod's folder, else the game's (SOS-155). */
    public Path savePath(String file) {
        return DataFolders.layout().save(file);
    }

    /** Deletes a campaign save wherever it is: an autosave the campaign's rotation dropped. */
    public void deleteSave(String file) {
        try {
            for (Path p : DataFolders.layout().saveCandidates(file))
                Files.deleteIfExists(p);
        } catch (IOException e) {
            throw new UncheckedIOException("Polis: can't delete the old campaign autosave " + file, e);
        }
    }

    /** Leaving the setup from the loaded game: the game is vanilla again for the menu and whatever is played next. */
    public void endSession() {
        if (Engine.active())
            Engine.end();
    }

    /**
     * After the load, at step 0: every PC's human (PC number = slot), the same on every PC, and the shared seed. In
     * co-op every PC's human is slot 0, the one city every player plays (spec §5 Co-op).
     */
    public void humans(int[] slots, int seed, boolean coop) {
        for (int slot : slots)
            Engine.pcHuman(slot, coop ? 0 : slot);
        Engine.seed(seed);
    }

    /**
     * A joining PC's own city at its capital: the save holds the host's city, and each PC runs only its own (own-city
     * mode, ADR 0005). The engine makes it as vanilla's StageFinish does, keeping the world state the city's generation
     * would change on this PC only (SOSDET Engine.ownCityAt, hook 18; the landing view's Regenerate goes through it too).
     */
    public void ownCity(int x, int y) {
        Engine.ownCityAt(x, y);
    }

    /** This PC's own city now: how many of its entry points are active (none: no roads, SOS-75). */
    public int activeEntries() {
        return SETT.ENTRY().points.active().size();
    }

    /**
     * Opens vanilla's landing view while this PC's city has no people, as a new game starts in it. A city's generation
     * opens it ({@code SETT.CreateFromWorldMap} clears the city view), so a joiner's own city has it; a loaded save
     * opens it too ({@code SettView}'s loader), but the save's first view, the world, replaces it, so the host's city
     * didn't (owner's playtest, 2026-10-25). Until the landing the game can't start.
     */
    public void openLanding() {
        if (POP.tot() == 0)
            VIEW.s().clear();
    }

    /** This PC's landing party is placed: its city has people, as vanilla's landing view checks (SettViewStart). */
    public boolean landed() {
        return POP.tot() > 0;
    }

    /** This PC's city's people now, for the test autopilot's events. */
    public int population() {
        return POP.tot();
    }

    /**
     * Vanilla's landing view is open. Once the party is placed it closes itself on its next update, after giving the
     * player the faction's custom bonuses and starting the game ({@code SettViewStart}'s tool); every load of a landed
     * city opens it again for that one update.
     */
    public boolean landingOpen() {
        return VIEW.current() instanceof view.sett.SettViewStart;
    }

    /** The engine's world hash at step 0, compared on every PC (SOSDET Engine.worldHash). */
    public long worldHash() {
        return Engine.worldHash();
    }

    /** Names the start state for the AI log: the first 8 bytes of the save's SHA-256, the same on every PC. */
    public static long startId(byte[] save) {
        return Campaign.idOf(save);
    }

    /** Never 0: 0 means vanilla loading (Engine.armLoadSeed). */
    private static int loadSeed(int seed) {
        return seed == 0 ? 1 : seed;
    }

    private static void deleteTree(Path dir) {
        if (dir == null)
            return;
        try (var files = Files.list(dir)) {
            for (Path f : (Iterable<Path>) files::iterator)
                Files.deleteIfExists(f);
            Files.deleteIfExists(dir);
        } catch (IOException e) {
            LOG.err("Polis: can't delete the temporary folder " + dir + ": " + e);
        }
    }
}
