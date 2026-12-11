package polis.session;

import java.util.ArrayList;
import java.util.List;

import polis.campaign.Campaign;
import polis.campaign.HandoffNote;
import polis.campaign.MapMarker;
import polis.campaign.SaveOrder;
import polis.lobby.Builds;
import polis.lobby.LobbyPlayer;
import polis.log.SessionLog;
import polis.net.ConditionedNode;
import polis.net.Message;
import polis.net.Pieces;
import polis.net.Node;
import polis.net.RecordingNode;
import polis.setup.FactionPick;
import polis.setup.FactionStep;
import polis.setup.FactionWorld;
import polis.setup.MapOptions;
import polis.setup.MapStatus;
import polis.setup.MapStep;
import polis.setup.MapWorld;
import polis.setup.TitlesMode;

/**
 * The setup on another PC, joined: this PC follows the host's builds and generations in the order they arrive, and
 * loads each generation's terrain as the host sends it: vanilla's generator would make another map here
 * (setup-map-step.md §7).
 */
public final class JoinedSetup implements SetupSession {

    private final Node node;
    private final MapWorld world;
    private final FactionWorld factionWorld;
    private final MapStep step;
    private final Pieces.Receiver terrain = new Pieces.Receiver();
    private List<LobbyPlayer> players;
    /** The factions step from the host's confirm on; null before. */
    private FactionStep factions;
    private final Pieces.Receiver worldParts = new Pieces.Receiver();
    /** The host's world once all its pieces are here, until this PC takes it to load; null otherwise. */
    private byte[] save;
    /** Co-op from a save (spec §5 Co-op): this PC loads the host's save, which follows the slot map; no map, no picks. */
    private final boolean fromSave;
    /** The lobby's titles setting (spec §5 Titles). */
    private final TitlesMode titles;
    /** This PC's picks when a vote for a new world passed, without a location; null before. */
    private FactionPick keptPick;
    private final Cursors cursors = new Cursors();
    private final CameraViews cameras = new CameraViews();
    private final MapPings mapPings = new MapPings();
    private String handoff = "";
    private List<MapMarker> markers = List.of();
    private final Chat chat;
    private final Pauses pauses = new Pauses();
    private final RestartVotes restartVotes = new RestartVotes();
    /** The loading window, as the host opens and closes it, and as this PC opens it for a freeze it sees ahead (SOS-158). */
    private final Loading loading = new Loading();
    /** For the playtest log: the network's news (SOS-177). */
    private final Notes notes = new Notes();
    /** The playtest log, carried from the lobby to a restart's session (SOS-246); null when none was kept. */
    private SessionLog log;
    /** The engine's streams once this PC plays; null before. */
    private EngineLink link;
    private final Pieces.Receiver resyncParts = new Pieces.Receiver();
    /** The host's latest world resync once all of it is here, until this PC takes it to load; null otherwise. */
    private WorldResync resync;
    private Campaign campaign;
    /** The host's latest save order, until this PC takes it. */
    private SaveOrder saveOrder;
    private int doneNumber;
    private String doneOutcome;
    private boolean closed;
    private String closedReason;
    private int changes;
    private final Builds builds;
    /** Co-op (spec §5 Co-op): this PC joins a running game, and waits for the host to let it in. */
    private final boolean candidate;
    /** Replaced by a restart's setup: this one reads nothing more. */
    private boolean replaced;
    /** Co-op (spec §5 Co-op), this PC joins the running game: what its engine session needs, once the host sent it; else null. */
    private Message.CoopEnter coopEnter;
    /**
     * Co-op, this PC joins the running game: the host's game is all here. This PC reads nothing more until it plays, so
     * no piece of the streams that follow arrives before its engine can take it.
     */
    private boolean coopEntered;
    /** Co-op, in play: the step the host holds every PC at for a player who joins; -1 before the first. */
    private long coopJoinHold = -1;

    /**
     * Takes over a started lobby's connection to the host, this PC's player id, the players, the chat and this PC's
     * builds. {@code candidate}: this PC asked to join a running game, and the host let it in. {@code fromSave}: from
     * the host's save, which follows its slot map.
     */
    JoinedSetup(Node node, int localId, List<LobbyPlayer> players, MapWorld world, FactionWorld factionWorld,
            TitlesMode titles, boolean fromSave, Chat chat, Builds builds, boolean candidate) {
        this.candidate = candidate;
        this.node = node;
        this.fromSave = fromSave;
        this.titles = titles;
        this.chat = chat;
        this.builds = builds;
        this.world = world;
        this.factionWorld = factionWorld;
        this.players = List.copyOf(players);
        this.step = MapStep.joiner(localId);
        if (fromSave || candidate) // co-op, joining the running game too: the host's slots follow
            factions = FactionStep.coopJoiner(localId);
    }

    @Override
    public void update() {
        Node.Event e;
        while (!closed && !replaced && step.pendingBuild() == 0 && !waitingToPlay() && (e = node.poll()) != null) {
            switch (e) {
                case Node.Event.Connected c -> {
                    // Only the host's connection, made in the lobby.
                }
                case Node.Event.Received r -> {
                    received(r.message());
                    // The live overlays and chat update independently of the roster and setup status.
                    if (!(r.message() instanceof Message.Stream) && !(r.message() instanceof Message.Cursor)
                            && !(r.message() instanceof Message.Chat) && !(r.message() instanceof Message.MapPing)
                            && !(r.message() instanceof Message.PlayerCamera))
                        changes++;
                }
                case Node.Event.Disconnected d -> {
                    if (d.peer() == Node.HOST) // in play, the host quit or crashed: spec §11 Host disconnect
                        close(link == null ? "Lost the connection to the host. " + d.reason()
                                : "The host disconnected. " + d.reason() + " Resume the campaign from Load Saved Lobby.");
                    else if (d.peer() < 0)
                        notes.add(d.reason()); // the network's own news, such as a broken line it waits for (SOS-178)
                }
            }
            if (e instanceof Node.Event.Received r && r.message() instanceof Message.Loading l && l.open())
                break; // the window draws before what follows it, a terrain or a world that freezes this PC, is read
        }
        loading.frame(nowMs());
    }

    @Override
    public Loading loading() {
        return loading;
    }

    /** A joining PC opens a window only for a freeze it sees ahead; the host closes it. */
    @Override
    public void announceLoading(Loading.Kind kind, long key, String text, boolean open) {
        if (open)
            loading.open(kind, key, text, nowMs());
    }

    private static long nowMs() {
        return System.nanoTime() / 1_000_000;
    }

    @Override
    public void report(Message.Report piece) {
        if (link != null)
            node.send(Node.HOST, piece);
    }

    @Override
    public Chat chat() {
        return chat;
    }

    @Override
    public void say(String text) {
        String out = chat.outgoing(text, System.nanoTime());
        if (out != null)
            node.send(Node.HOST, new Message.Chat(localPlayerId(), out));
    }

    @Override
    public Pauses pauses() {
        return pauses;
    }

    @Override
    public void pause(boolean paused) {
        node.send(Node.HOST, new Message.Pause(localPlayerId(), paused));
    }

    @Override
    public RestartVotes restartVotes() {
        return restartVotes;
    }

    @Override
    public void callRestart(long subject) {
        if (!closed)
            node.send(Node.HOST, new Message.RestartCall(subject));
    }

    @Override
    public void answerRestart(int vote, boolean yes) {
        if (!closed)
            node.send(Node.HOST, new Message.RestartAnswer(vote, yes));
    }

    /**
     * A vote for a new world passed (spec §5): back to the map step, as the host goes; the host's next build follows.
     * This PC's picks are kept without a location.
     */
    private void newWorld() {
        if (factions != null && factions.ownPick() != null)
            keptPick = factions.ownPick().at(FactionPick.NONE, FactionPick.NONE);
        factions = null;
        step.reopen();
        changes++;
    }

    @Override
    public FactionPick keptPick() {
        return keptPick;
    }

    @Override
    public TitlesMode titles() {
        return titles;
    }

    /** Nothing: only the host counts the votes. */
    @Override
    public void checkRestart(String refusal) {
    }

    private void received(Message m) {
        switch (m) {
            case Message.Loading l -> {
                Loading.Kind kind = Loading.Kind.values()[l.kind()];
                if (l.open())
                    loading.open(kind, l.key(), l.text(), nowMs());
                else
                    loading.close(kind, l.key(), nowMs(), "by the host");
            }
            case Message.MapBuild b -> step.onBuild(b.buildId(), b.size());
            case Message.MapGenerate g -> {
                // A generation of a build this PC doesn't have is answered at once; otherwise its terrain follows.
                if (step.onGenerate(g.genId(), g.buildId(), g.mapType(), g.latitude(), g.seed()) && step.pendingGeneration() == null)
                    sendResult();
            }
            case Message.MapTerrain t -> {
                byte[] bytes = terrain.accept(t.genId(), t.index(), t.count(), t.bytes());
                MapOptions pending = step.pendingGeneration();
                if (bytes == null || pending == null || t.genId() != step.genId())
                    return;
                load(pending, bytes);
                sendResult();
            }
            case Message.MapConfirm c -> {
                if (step.onConfirm(c.genId(), c.hash())) {
                    world.lock();
                    factions = FactionStep.coopJoiner(step.localPlayerId());
                }
            }
            case Message.Picks p when factions != null -> {
                List<FactionStep.PlayerPick> before = factions.table();
                if (factions.onPicks(p.picks()))
                    chat.readyChanged(before, factions.table(), players);
            }
            case Message.SlotMap s when factions != null -> {
                if (!factions.onSlotMap(s.transfer(), s.slots()) && !factions.initialized())
                    close("The host built a world without a place for you.");
            }
            case Message.CoopEnter c when candidate && coopEnter == null -> { // co-op: let into the running game
                coopEnter = c;
                campaign = c.campaign();
                if (!factions.onSlotMap(c.transfer(), c.slots()))
                    close("The host let you into its game without a PC number for you.");
            }
            case Message.CoopJoin j when link != null -> { // co-op: a player joins; every PC holds for the host's game
                if (j.playerId() == localPlayerId()) {
                    close("The host said this PC joins the game it plays in.");
                    return;
                }
                factions.coopAdded(j.playerId(), j.pc());
                coopJoinHold = j.holdStep();
                notes.add("player " + j.playerId() + " joins as PC " + j.pc() + "; holding at step " + j.holdStep());
            }
            case Message.Notice n -> chat.notice(n.text());
            case Message.WorldPart w when factions != null && factions.initialized() -> {
                byte[] all = worldParts.accept(w.transfer(), w.index(), w.count(), w.bytes());
                if (all != null && w.transfer() == factions.transfer())
                    save = all;
            }
            case Message.WorldPlayers p when factions != null -> factions.onProgress(p.transfer(), p.players());
            case Message.Go g when factions != null -> factions.onGo(g.transfer());
            case Message.MapPlayers p -> step.onPlayers(p.buildId(), p.genId(), p.players());
            case Message.Roster r -> {
                players = r.players();
                cursors.retain(players);
                cameras.retain(players);
                mapPings.retain(players);
            }
            case Message.Stream s when link != null -> {
                String problem = link.problem(s);
                if (problem != null)
                    close("The host sent a broken game stream: " + problem);
                else
                    link.in(s);
            }
            // in play at a desync; in co-op also the host's landing, before the game starts (spec §5 Co-op)
            case Message.Resync r when link != null || factions != null && factions.initialized() && !factions.started() -> {
                byte[] all = resyncParts.accept(r.transfer(), r.index(), r.count(), r.bytes());
                if (all == null)
                    return;
                try {
                    resync = WorldResync.unpack(r.step(), all);
                } catch (IllegalArgumentException e) {
                    close("The host sent a broken world resync: " + e.getMessage());
                    return;
                }
                if (coopEnter != null && link == null) { // co-op, joining the running game: the save to load first
                    save = resync.save();
                    coopEntered = true;
                }
            }
            case Message.SaveAt s when link != null -> {
                saveOrder = s.order();
                campaign = s.order().campaign();
            }
            case Message.SaveDone d when link != null -> {
                doneNumber = d.number();
                doneOutcome = d.outcome();
            }
            case Message.Pause p -> pauses.heard(p);
            case Message.RestartVote v -> {
                restartVotes.heard(v);
                if (v.state() == Message.RestartVote.PASSED && v.battle() == Message.RestartCall.NEW_WORLD)
                    newWorld();
            }
            case Message.Chat c -> chat.heard(c.playerId(), players, c.text());
            case Message.PlayerCamera c -> {
                if (playing() && c.playerId() != localPlayerId() && hasPlayer(c.playerId()))
                    cameras.received(c.playerId(), c.view(), System.nanoTime());
            }
            case Message.MapPing p -> {
                if (playing() && hasPlayer(p.playerId()))
                    mapPings.set(p.playerId(), p.world(), p.x(), p.y(), p.label(), System.nanoTime());
            }
            case Message.SavedMarkers s -> markers = s.markers();
            case Message.CityHandoff h -> {
                String clean = HandoffNote.clean(h.text());
                if (!handoff.equals(clean)) {
                    handoff = clean;
                    if (!handoff.isEmpty())
                        chat.notice("The host left a campaign note in City Handoff.");
                }
            }
            case Message.Cursor c -> {
                if (c.playerId() != localPlayerId())
                    cursors.set(c.playerId(), c.place(), c.x(), c.y());
            }
            case Message.Refused f -> close(f.reason().text);
            case Message.Leave l -> close("The host closed the game.");
            case Message.Unsupported u -> close("The host runs another version of the mod (protocol " + u.version() + ").");
            default -> close("The host sent a message that doesn't belong in the setup.");
        }
    }

    private boolean hasPlayer(int id) {
        for (LobbyPlayer p : players)
            if (p.id() == id)
                return true;
        return false;
    }

    @Override
    public int rttMs(int playerId) {
        return playerId == hostId() ? node.rttMs(Node.HOST) : -1;
    }

    @Override
    public long hostSilentMs() {
        return link == null ? 0 : node.silentMs(Node.HOST);
    }

    private void load(MapOptions options, byte[] bytes) {
        long hash;
        try {
            hash = world.load(options, bytes);
        } catch (IllegalArgumentException e) {
            // The adapter logged why; the host sees this PC's error and can't confirm.
            step.generated(step.genId(), 0, MapStatus.BAD_TERRAIN);
            return;
        }
        step.generated(step.genId(), hash, MapStatus.OK);
    }

    private void sendResult() {
        node.send(Node.HOST, new Message.MapResult(step.genId(), step.hash(), step.status()));
    }

    private void close(String reason) {
        node.close();
        closed = true;
        closedReason = reason;
        changes++;
    }

    private boolean waitingToPlay() {
        return (coopEntered || factions != null && factions.started()) && link == null;
    }

    @Override
    public void play(EnginePort port) {
        if (factions == null || !factions.started() || link != null)
            throw new IllegalStateException("Polis: play before the start, or twice");
        link = new EngineLink(false, factions.slotOf(localPlayerId()), factions.slotOf(hostId()), port);
    }

    @Override
    public EngineLink.Traffic traffic() {
        return link == null ? new EngineLink.Traffic(0, 0, 0, 0) : link.traffic();
    }

    @Override
    public ConditionedNode testNetwork() {
        return RecordingNode.under(node) instanceof ConditionedNode c ? c : null;
    }

    @Override
    public boolean playing() {
        return link != null;
    }

    @Override
    public void exchange() {
        if (closed || replaced)
            return;
        for (Message.Stream s : link.out())
            node.send(Node.HOST, s);
    }

    @Override
    public void resync(WorldResync r) {
        throw new IllegalStateException("Polis: only the host resyncs the world");
    }

    @Override
    public boolean fromSave() {
        return fromSave;
    }

    @Override
    public WorldResync takeResync() {
        WorldResync r = resync;
        resync = null;
        return r;
    }

    @Override
    public void cursor(int place, int x, int y) {
        if (!closed && cursors.own(place, x, y, System.nanoTime()))
            node.send(Node.HOST, new Message.Cursor(localPlayerId(), place, x, y));
    }

    @Override
    public void camera(CameraViews.Place place, int x, int y, int zoom) {
        if (!closed && playing()) {
            CameraViews.View view = cameras.outgoing(place, x, y, zoom, System.nanoTime());
            if (view != null)
                node.send(Node.HOST, new Message.PlayerCamera(localPlayerId(), view));
        }
    }

    @Override
    public CameraViews cameras() {
        return cameras;
    }

    @Override
    public void ping(boolean world, int x, int y, String label) {
        if (!closed && playing() && mapPings.contains(world, x, y))
            node.send(Node.HOST, new Message.MapPing(localPlayerId(), world, x, y, MapPings.cleanLabel(label)));
    }

    @Override
    public MapPings mapPings() {
        return mapPings;
    }

    @Override
    public String handoff() {
        return handoff;
    }

    @Override
    public void setHandoff(String text) {
        // Only the host edits the note.
    }

    @Override
    public List<MapMarker> markers() {
        return markers;
    }

    @Override
    public void saveMarker(MapMarker marker) {
        if (!closed && playing() && mapPings.contains(marker.world(), marker.x(), marker.y()))
            node.send(Node.HOST, new Message.SaveMarker(marker));
    }

    @Override
    public void removeMarker(int id) {
        if (!closed && playing() && id > 0)
            node.send(Node.HOST, new Message.RemoveMarker(id));
    }

    @Override
    public Cursors cursors() {
        return cursors;
    }

    @Override
    public boolean isHost() {
        return false;
    }

    @Override
    public int localPlayerId() {
        return step.localPlayerId();
    }

    @Override
    public List<LobbyPlayer> players() {
        return players;
    }

    @Override
    public MapStep step() {
        return step;
    }

    @Override
    public void build(int size) {
        throw new IllegalStateException("Polis: only the host starts a build");
    }

    @Override
    public void built() {
        int buildId = step.pendingBuild();
        step.built(buildId);
        node.send(Node.HOST, new Message.BuildReady(buildId));
        changes++;
    }

    @Override
    public void generate(MapOptions options) {
        throw new IllegalStateException("Polis: only the host generates a map");
    }

    @Override
    public MapOptions choices() {
        return step.options();
    }

    @Override
    public void confirm() {
        throw new IllegalStateException("Polis: only the host confirms the map");
    }

    @Override
    public FactionStep factions() {
        return factions;
    }

    @Override
    public void pick(FactionPick pick) {
        if (factions == null)
            throw new IllegalStateException("Polis: picks before the map is confirmed");
        factions.ownPick(pick);
        node.send(Node.HOST, new Message.Pick(pick));
        changes++;
    }

    @Override
    public void ready(boolean ready) {
        if (factions == null)
            throw new IllegalStateException("Polis: ready before the map is confirmed");
        factions.ownReady(ready);
        node.send(Node.HOST, new Message.Ready(ready));
        changes++;
    }

    @Override
    public String locationProblem(int x, int y) {
        if (factions == null)
            throw new IllegalStateException("Polis: a location before the map is confirmed");
        return factions.locationProblem(x, y, factionWorld::locationProblem);
    }

    @Override
    public void initialize() {
        throw new IllegalStateException("Polis: only the host initializes the world");
    }

    /** Co-op (spec §5 Co-op): this PC asked to join a running game. */
    @Override
    public boolean candidate() {
        return candidate;
    }

    @Override
    public byte[] takeWorld() {
        byte[] s = save;
        save = null;
        return s;
    }

    @Override
    public void worldLoaded(long hash) {
        factions.loaded(hash);
        if (coopEnter == null) // joining the running co-op game, this PC loads the host's game next: the host waits for nothing
            node.send(Node.HOST, new Message.Loaded(factions.transfer(), hash));
        changes++;
    }

    /** Joining the running co-op game, this PC loaded the host's game: it plays at once, and the host hears it. */
    @Override
    public void startSpot() {
        if (coopEnter != null)
            factions.lateGo();
        node.send(Node.HOST, new Message.StartSpot(factions.transfer()));
        changes++;
    }

    @Override
    public Message.CoopEnter coopEnter() {
        return coopEnter;
    }

    @Override
    public long coopJoinHold() {
        return coopJoinHold;
    }

    @Override
    public void leave() {
        if (closed)
            return;
        node.send(Node.HOST, new Message.Leave());
        close("You left the game.");
    }

    @Override
    public int changes() {
        return changes;
    }

    @Override
    public boolean closed() {
        return closed;
    }

    @Override
    public String closedReason() {
        return closedReason;
    }

    @Override
    public String network() {
        return node.describe();
    }

    @Override
    public Builds builds() {
        return builds;
    }

    /** The host's player id: the roster's host. */
    private int hostId() {
        for (LobbyPlayer p : players)
            if (p.host())
                return p.id();
        throw new IllegalStateException("Polis: the players have no host: " + players);
    }

    @Override
    public Campaign campaign() {
        return campaign;
    }

    @Override
    public void orderSave(SaveOrder order) {
        throw new IllegalStateException("Polis: only the host orders a campaign save");
    }

    @Override
    public SaveOrder takeSaveOrder() {
        SaveOrder o = saveOrder;
        saveOrder = null;
        return o;
    }

    @Override
    public void askQuit() {
        if (!closed)
            node.send(Node.HOST, new Message.QuitAsk());
    }

    /** None: only the host takes a player's ask to quit. */
    @Override
    public int takeQuitAsk() {
        return -1;
    }

    @Override
    public void saved(int number, long hash, String problem) {
        if (!closed)
            node.send(Node.HOST, new Message.Saved(number, hash, problem == null ? "" : problem));
    }

    @Override
    public String takeSaveDone(int number) {
        if (doneOutcome == null || doneNumber != number)
            return null;
        String o = doneOutcome;
        doneOutcome = null;
        return o;
    }

    /** Players lost and heard again; any other network problem of a joining PC closes its session ({@link #closedReason()}). */
    @Override
    public String takeNote() {
        return notes.take();
    }

    @Override
    public SessionLog log() {
        return log;
    }

    @Override
    public void keepLog(SessionLog log) {
        this.log = log;
    }
}
