package polis.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import polis.campaign.Campaign;
import polis.campaign.CampaignRecord;
import polis.campaign.MapMarker;
import polis.session.CameraViews;
import polis.campaign.CampaignStoreTest;
import polis.campaign.SaveOrder;
import polis.lobby.Builds;
import polis.lobby.GameFiles;
import polis.lobby.LobbyPlayer;
import polis.lobby.LobbySettings;
import polis.lobby.Refusal;
import polis.setup.FactionPick;
import polis.setup.FactionStep;
import polis.setup.MapStatus;
import polis.setup.MapStep.PlayerState;
import polis.setup.MapStep.PlayerStatus;

class ProtocolTest {

    /** Every campaign on the wire is co-op now, so a decoded one is: the one all its messages carry. */
    private static final Campaign COOP = new Campaign(CampaignStoreTest.CAMPAIGN_FOR_TESTS.id(),
            CampaignStoreTest.CAMPAIGN_FOR_TESTS.name(), CampaignStoreTest.CAMPAIGN_FOR_TESTS.seed(),
            CampaignStoreTest.CAMPAIGN_FOR_TESTS.difficulty(), CampaignStoreTest.CAMPAIGN_FOR_TESTS.players(),
            polis.setup.TitlesMode.NONE);

    @Test
    void everyMessageRoundTrips() throws IOException {
        List<Message> all = List.of(
            new Message.Hello("Ann", -42L, new Builds("0.71.44", 1, 2, new GameFiles(3, List.of()))),
            new Message.Welcome(3, new LobbySettings("hard", 8)),
            new Message.Welcome(5, new LobbySettings("hard", 8)),
            new Message.Welcome(6, new LobbySettings("hard", 8).withTitles(polis.setup.TitlesMode.HOST)),
            new Message.Welcome(7, new LobbySettings("hard", 4, polis.setup.TitlesMode.NONE)),
            new Message.Welcome(8, new LobbySettings("hard", 4).withFromSave("Jamtopia, save 3")),
            new Message.Roster(List.of(new LobbyPlayer(0, "Ann", true), new LobbyPlayer(5, "Bøb", false))),
            new Message.Refused(Refusal.FULL),
            new Message.Hello("Bob", 7L, new Builds("0.71.44", 1, 2, new GameFiles(-5, List.of(
                    new GameFiles.Mod("SOSDET", "1.0-beta", 11), new GameFiles.Mod("Région rework", "0.71.44.17", Long.MIN_VALUE))))),
            new Message.Refused(Refusal.WRONG_FILES, List.of("Mod 'X' 1.2: you have it enabled, the host doesn't.", "")),
            new Message.Start(),
            new Message.Leave(),
            new Message.MapBuild(1, 512),
            new Message.BuildReady(Integer.MAX_VALUE),
            new Message.MapGenerate(3, 2, "", 100, Integer.MAX_VALUE),
            new Message.MapGenerate(4, 2, "Ödland map", 0, 0),
            new Message.MapTerrain(3, 0, 1, new byte[0]),
            new Message.MapTerrain(3, 2, 3, new byte[] {1, -2, 3}),
            new Message.MapTerrain(Integer.MAX_VALUE, Pieces.MAX_PIECES - 1, Pieces.MAX_PIECES, new byte[Pieces.PIECE_BYTES]),
            new Message.Pick(new FactionPick("HUMAN", "Ånn's Realm", "Ruler", new byte[] {7, 8}, 511, 0)),
            new Message.Pick(new FactionPick("CANTOR", "B", "Ruler", new byte[0], FactionPick.NONE, FactionPick.NONE)),
            new Message.Ready(true),
            new Message.Ready(false),
            new Message.Picks(List.of(new FactionStep.PlayerPick(0, new FactionPick("HUMAN", "A", "Ruler", new byte[] {1}, 3, 4), null, true),
                new FactionStep.PlayerPick(7, new FactionPick("HUMAN", "B", "Ruler", new byte[] {2}, FactionPick.NONE, FactionPick.NONE), "too close", false))),
            new Message.SlotMap(1, List.of(new FactionStep.PlayerSlot(0, 0), new FactionStep.PlayerSlot(7, 15), new FactionStep.PlayerSlot(8, 37))),
            new Message.WorldPart(1, 0, 2, new byte[] {9, 8, 7}),
            new Message.Running(),
            new Message.Loaded(1, Long.MIN_VALUE),
            new Message.StartSpot(1),
            new Message.WorldPlayers(1, List.of(new FactionStep.PlayerProgress(0, FactionStep.Progress.READY),
                new FactionStep.PlayerProgress(7, FactionStep.Progress.MISMATCH))),
            new Message.Go(Integer.MAX_VALUE),
            new Message.Cursor(7, polis.session.Cursors.WORLD, -3, Integer.MAX_VALUE),
            new Message.Cursor(3, polis.session.Cursors.city(15), 4, 5),
            new Message.Cursor(4, polis.session.Cursors.battle(15), 6, 7),
            new Message.Cursor(5, polis.session.Cursors.BATTLE, 8, 9),
            new Message.Stream(StreamKind.AI_LOG, 0, 0, 0, new byte[0]),
            new Message.Stream(StreamKind.HASHES, 15, Long.MAX_VALUE, 7, new byte[Protocol.MAX_STREAM_PIECE]),
            new Message.Cursor(0, polis.session.Cursors.OFF, 0, 0),
            new Message.PlayerCamera(8, new CameraViews.View(CameraViews.Place.CITY, -16, 128, 3)),
            new Message.PlayerCamera(2, new CameraViews.View(CameraViews.Place.WORLD, 200, 150, 0)),
            new Message.PlayerCamera(7, CameraViews.View.OFF),
            new Message.Pause(7, true),
            new Message.Loading(polis.session.Loading.Kind.BATTLE_END.ordinal(), Long.MAX_VALUE, "The battle is over…", true),
            new Message.Loading(0, 0, "", false),
            new Message.Chat(7, "Привет, world"),
            new Message.Chat(0, "x".repeat(polis.session.Chat.MAX_TEXT)),
            new Message.MapPing(7, true, 135, 42, "Quarry"),
            new Message.MapPing(0, false, 0, 0, ""),
            new Message.CityHandoff("Finish the north wall."),
            new Message.CityHandoff(""),
            new Message.SaveMarker(new MapMarker(0, false, 14, 81, MapMarker.Symbol.DEFEND, "Gate")),
            new Message.RemoveMarker(34),
            new Message.SavedMarkers(List.of(new MapMarker(34, true, 88, 128, MapMarker.Symbol.ALERT, ""))),
            new Message.SaveAt(new SaveOrder(11, 300, CampaignRecord.Kind.AUTO, 3, COOP, false,
                    SaveOrder.NO_QUITTER, "Reserve iron.",
                    List.of(new MapMarker(4, false, 12, 29, MapMarker.Symbol.FOOD, "Granary")))),
            new Message.Resync(1, 0, 0, 1, new byte[0]),
            new Message.Resync(Integer.MAX_VALUE, Long.MAX_VALUE, 2, 3, new byte[Pieces.PIECE_BYTES]),
            new Message.SaveAt(new SaveOrder(1, 0, CampaignRecord.Kind.SAVE, 0, COOP, false)),
            new Message.SaveAt(new SaveOrder(Integer.MAX_VALUE, Long.MAX_VALUE, CampaignRecord.Kind.AUTO, 10, COOP, true)),
            new Message.Saved(2, Long.MIN_VALUE, ""),
            new Message.Saved(2, 0, "past the save step"),
            new Message.SaveDone(5, ""),
            new Message.SaveAt(new SaveOrder(6, 90, CampaignRecord.Kind.AUTO, 3,
                    new Campaign(7, "Ann's campaign", 1, "normal", List.of(new Campaign.Player(1, "Ann", 0),
                            new Campaign.Player(2, "Bob", 1)), polis.setup.TitlesMode.NONE), false)),
            new Message.RestartCall(0),
            new Message.RestartCall(Long.MAX_VALUE),
            new Message.RestartCall(Message.RestartCall.NEW_WORLD),
            new Message.RestartVote(2, 0, Message.RestartCall.NEW_WORLD, Message.RestartVote.PASSED, 2, 3, ""),
            new Message.RestartVote(1, 0, 123_456_789L, Message.RestartVote.OPEN, 1, 3, ""),
            new Message.RestartVote(Integer.MAX_VALUE, 7, 0, Message.RestartVote.CANCELLED, 0, 16, "That battle is over."),
            new Message.RestartVote(0, 3, 5, Message.RestartVote.REFUSED, 0, 0, "Another restart vote is open."),
            new Message.RestartAnswer(1, true),
            new Message.RestartAnswer(Integer.MAX_VALUE, false),
            new Message.CoopJoin(4, 63, 9000),
            new Message.CoopJoin(0, 1, 0),
            new Message.CoopEnter(0x1234_5678_9ABC_DEF0L, -5, 2, COOP,
                    List.of(new FactionStep.PlayerSlot(0, 0), new FactionStep.PlayerSlot(9, 63))),
            new Message.Notice("Cid joined the game."),
            new Message.Notice(""),
            new Message.Refused(Refusal.DROPPED),
            new Message.Refused(Refusal.OUT_OF_SYNC),
            new Message.Heartbeat(1794149400266L, 0, 0, 0),
            new Message.Heartbeat(5, 1794149400266L, 37, 912),
            new Message.Sequenced(1, new Message.Leave()),
            new Message.Sequenced(Long.MAX_VALUE, new Message.Chat(3, "seq")),
            new Message.Resume(0x1234_5678_9ABC_DEF0L, 0, 1),
            new Message.Resume(-7, 41, 0),
            new Message.Resumed(-1),
            new Message.Resumed(1_000_000),
            new Message.SaveAt(new SaveOrder(7, 120, CampaignRecord.Kind.SAVE, 0, COOP, true, 5)),
            new Message.SaveAt(new SaveOrder(8, 120, CampaignRecord.Kind.SAVE, 0, COOP, true, 0)),
            new Message.QuitAsk(),
            new Message.Report("20261102-232627-join-Adam_Smith.log", -1, 0, new byte[] {7, 8}),
            new Message.Report("MP campaign-1a19dc070d3-47002c-ce336261-22d.save", Message.Report.MAX_TOTAL,
                    Message.Report.MAX_TOTAL - Protocol.MAX_STREAM_PIECE, new byte[Protocol.MAX_STREAM_PIECE]),
            new Message.SaveDone(5, "Bob couldn't save: disk full\nCid's world differs from the host's"),
            new Message.MapResult(3, -1L, MapStatus.OK),
            new Message.MapResult(4, 0L, MapStatus.WRONG_BUILD),
            new Message.MapConfirm(3, Long.MIN_VALUE),
            new Message.MapPlayers(2, 0, List.of(new PlayerStatus(0, PlayerState.BUILDING))),
            new Message.MapPlayers(2, 3, List.of(new PlayerStatus(0, PlayerState.GENERATED), new PlayerStatus(7, PlayerState.MISMATCH),
                new PlayerStatus(9, PlayerState.ERROR))));
        for (Message m : all)
            assertEquals(m, Protocol.decode(Protocol.encode(m)));
    }

    @Test
    void everyMessageStartsWithTheVersion() {
        byte[] b = Protocol.encode(new Message.Start());
        assertEquals(Protocol.VERSION, ((b[0] & 0xFF) << 8) | (b[1] & 0xFF));
    }

    @Test
    void anotherVersionIsRecognisedWithoutReadingTheRest() throws IOException {
        byte[] b = {0, 99, 1, 2, 3};
        assertEquals(new Message.Unsupported(99), Protocol.decode(b));
    }

    @Test
    void aVersionOneMessageIsUnsupported() throws IOException {
        byte[] start = Protocol.encode(new Message.Start());
        start[1] = 1;
        assertEquals(new Message.Unsupported(1), Protocol.decode(start));
    }

    /** Spec §5, the co-op split: a separate-cities build (protocol 42) can't join this one. */
    @Test
    void aVersion42MessageDecodesAsUnsupported() throws IOException {
        byte[] start = Protocol.encode(new Message.Start());
        start[0] = 0;
        start[1] = 42;
        assertEquals(new Message.Unsupported(42), Protocol.decode(start));
    }

    @Test
    void aVersion43MessageDecodesAsUnsupported() throws IOException {
        byte[] start = Protocol.encode(new Message.Start());
        start[1] = 43;
        assertEquals(new Message.Unsupported(43), Protocol.decode(start));
    }

    @Test
    void mapMessagesWithBadValuesThrow() {
        assertRefused(new Message.MapBuild(0, 256));
        assertRefused(new Message.MapBuild(1, 127));
        assertRefused(new Message.MapBuild(1, 513));
        assertRefused(new Message.BuildReady(-1));
        assertRefused(new Message.MapGenerate(0, 1, "", 50, 1));
        assertRefused(new Message.MapGenerate(1, 0, "", 50, 1));
        assertRefused(new Message.MapGenerate(1, 1, "x".repeat(65), 50, 1));
        assertRefused(new Message.MapGenerate(1, 1, "", 101, 1));
        assertRefused(new Message.MapGenerate(1, 1, "", 50, -1));
        assertRefused(new Message.MapConfirm(0, 5));
        assertRefused(new Message.MapTerrain(0, 0, 1, new byte[1]));
        assertRefused(new Message.Pick(new FactionPick("HUMAN", "A", "Ruler", new byte[0], 512, 3)));
        assertRefused(new Message.Picks(List.of()));
        assertRefused(new Message.Picks(List.of(new FactionStep.PlayerPick(-1, new FactionPick("HUMAN", "A", "Ruler", new byte[0], 1, 1), null, false))));
        assertRefused(new Message.Picks(List.of(new FactionStep.PlayerPick(1, new FactionPick("HUMAN", "A", "Ruler", new byte[0], 1, 1), "x".repeat(257), false))));
        assertRefused(new Message.SlotMap(0, List.of(new FactionStep.PlayerSlot(0, 0))));
        assertRefused(new Message.SlotMap(1, List.of(new FactionStep.PlayerSlot(0, LobbySettings.MAX_SLOTS))));
        assertRefused(new Message.WorldPart(0, 0, 1, new byte[1]));
        assertRefused(new Message.WorldPart(1, 2, 2, new byte[1]));
        assertRefused(new Message.Loaded(0, 1));
        assertRefused(new Message.StartSpot(0));
        assertRefused(new Message.Go(0));
        assertRefused(new Message.WorldPlayers(1, List.of()));
        assertRefused(new Message.MapTerrain(1, 1, 1, new byte[1]));
        assertRefused(new Message.MapTerrain(1, 0, 0, new byte[1]));
        assertRefused(new Message.MapTerrain(1, 0, Pieces.MAX_PIECES + 1, new byte[1]));
        assertRefused(new Message.MapTerrain(1, 0, 1, new byte[Pieces.PIECE_BYTES + 1]));
        assertRefused(new Message.MapResult(0, 5, MapStatus.OK));

        byte[] result = Protocol.encode(new Message.MapResult(1, 5, MapStatus.OK));
        result[result.length - 1] = (byte) MapStatus.values().length;
        assertThrows(IOException.class, () -> Protocol.decode(result));
        List<PlayerStatus> one = List.of(new PlayerStatus(0, PlayerState.READY));
        assertRefused(new Message.MapPlayers(0, 1, one));
        assertRefused(new Message.MapPlayers(1, -1, one));
        assertRefused(new Message.MapPlayers(1, 1, List.of()));
        assertRefused(new Message.MapPlayers(1, 1, Collections.nCopies(17, one.get(0))));
        assertRefused(new Message.MapPlayers(1, 1, List.of(new PlayerStatus(-1, PlayerState.READY))));
        byte[] players = Protocol.encode(new Message.MapPlayers(1, 1, one));
        players[players.length - 1] = (byte) PlayerState.values().length;
        assertThrows(IOException.class, () -> Protocol.decode(players));

        byte[] stream = Protocol.encode(new Message.Stream(StreamKind.ORDERS, 1, 0, 0, new byte[] {1}));
        byte[] badKind = stream.clone();
        badKind[3] = (byte) StreamKind.values().length; // after the version (2 bytes) and the type
        assertThrows(IOException.class, () -> Protocol.decode(badKind));
        byte[] badPc = stream.clone();
        badPc[4] = (byte) LobbySettings.MAX_SLOTS;
        assertThrows(IOException.class, () -> Protocol.decode(badPc));
        assertThrows(IllegalArgumentException.class, () -> new Message.Stream(StreamKind.ORDERS, 1, -1, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> new Message.Stream(StreamKind.ORDERS, 1, 0, 0, new byte[Protocol.MAX_STREAM_PIECE + 1]));

        assertThrows(IllegalArgumentException.class, () -> new Message.Resync(1, -1, 0, 1, new byte[0]));
        byte[] resync = Protocol.encode(new Message.Resync(1, 5, 0, 1, new byte[] {1}));
        byte[] badStep = resync.clone();
        badStep[3] = (byte) 0x80; // the step's top byte, after the version and the type: negative
        assertThrows(IOException.class, () -> Protocol.decode(badStep));
        assertRefused(new Message.Resync(1, 5, 1, 1, new byte[] {1}));

        byte[] build = Protocol.encode(new Message.MapBuild(1, 256));
        assertThrows(IOException.class, () -> Protocol.decode(Arrays.copyOf(build, build.length - 1)));
    }

    /** A cursor's place out of range is refused. */
    @Test
    void aCursorWithABadPlaceIsRefused() {
        assertRefused(new Message.Cursor(0, polis.session.Cursors.BATTLE + 1, 0, 0));
    }

    /** Encoding doesn't check values (only decoding does), so a bad value reaches the decoder as it would from a bad peer. */
    /** A save order names a quitter only when it ends the session; a decoded one that breaks this is refused (SOS-79). */
    @Test
    void reportPiecesWithBadValuesThrow() {
        assertThrows(IllegalArgumentException.class, () -> new Message.Report("", -1, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> new Message.Report("a.save", 1, 0, new byte[2]));
        assertThrows(IllegalArgumentException.class, () -> new Message.Report("a.log", -2, 0, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> new Message.Report("a.log", -1, -1, new byte[0]));
    }

    /** SOS-158: a loading window of an unknown kind, a negative key or too long a text is refused. */
    @Test
    void restartVoteMessagesWithBadValuesThrow() {
        assertRefused(new Message.RestartCall(-1));
        assertRefused(new Message.RestartVote(-1, 0, 5, Message.RestartVote.OPEN, 1, 2, ""));
        assertRefused(new Message.RestartVote(1, -1, 5, Message.RestartVote.OPEN, 1, 2, ""));
        assertRefused(new Message.RestartVote(1, 0, -1, Message.RestartVote.OPEN, 1, 2, ""));
        assertRefused(new Message.RestartVote(1, 0, 5, Message.RestartVote.REFUSED + 1, 1, 2, ""));
        assertRefused(new Message.RestartVote(1, 0, 5, Message.RestartVote.PASSED, 3, 2, ""));
        assertRefused(new Message.RestartVote(1, 0, 5, Message.RestartVote.CANCELLED, 0, 2, "x".repeat(257)));
        assertRefused(new Message.RestartAnswer(0, true));
    }

    @Test
    void aLoadingWindowWithBadValuesIsRefused() {
        assertRefused(new Message.Loading(polis.session.Loading.Kind.values().length, 1, "x", true));
        assertRefused(new Message.Loading(0, -1, "x", true));
        assertRefused(new Message.Loading(0, 1, "x".repeat(257), true));
        assertRefused(new Message.Notice("x".repeat(513)));
    }

    private static void assertRefused(Message m) {
        byte[] b = Protocol.encode(m);
        assertThrows(IOException.class, () -> Protocol.decode(b), m.toString());
    }

    @Test
    void malformedMessagesThrow() {
        byte[] hello = Protocol.encode(new Message.Hello("Ann", 1, new Builds("0.71.44", 1, 2, new GameFiles(3, List.of()))));
        assertThrows(IOException.class, () -> Protocol.decode(Arrays.copyOf(hello, hello.length - 1)));
        assertThrows(IOException.class, () -> Protocol.decode(Arrays.copyOf(hello, hello.length + 1)));
        assertThrows(IOException.class, () -> Protocol.decode(new byte[] {0, (byte) Protocol.VERSION, 77}));
        assertThrows(IOException.class, () -> Protocol.decode(new byte[] {0, (byte) Protocol.VERSION, 4, 99}));
        byte[] tooMany = Protocol.encode(new Message.Welcome(1, new LobbySettings("hard", 8)));
        tooMany[tooMany.length - 3] = 9; // maxPlayers precedes titles and the from-save flag
        assertThrows(IOException.class, () -> Protocol.decode(tooMany));
    }
}
