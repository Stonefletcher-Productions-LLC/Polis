package polis.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class CampaignStoreTest {

    public static final Campaign CAMPAIGN_FOR_TESTS = new Campaign(0xF00DCAFE12345678L, "Ann's campaign", 777, "normal",
            List.of(new Campaign.Player(-5, "Ann", 0), new Campaign.Player(0x7FFF_0000_0000_0001L, "Bob=1", 1)));

    @TempDir
    Path dir;

    static CampaignRecord record(int number, CampaignRecord.Kind kind, long time) {
        return new CampaignRecord(CAMPAIGN_FOR_TESTS, number, kind, time, 1, "MP Ann's campaign " + number + ".save", 0x8000_0000_0000_0042L,
                false);
    }

    private static String asFormat8(CampaignRecord record) {
        String current = record.toText();
        return current.substring(0, current.indexOf("\nhandoff=") + 1).replaceFirst("format=9", "format=8");
    }

    /** The text of {@code r} as a format 7 record of the pre-split build wrote it. */
    private static String asFormat7(CampaignRecord r, boolean coop) {
        StringBuilder b = new StringBuilder(asFormat8(r).replace("format=8", "format=7"));
        int players = r.campaign().players().size();
        int at = b.indexOf("number=");
        StringBuilder flags = new StringBuilder();
        flags.append("coop=").append(coop).append('\n');
        for (int i = 0; i < players; i++)
            flags.append("player.").append(i).append(".removed=false\n")
                    .append("player.").append(i).append(".eliminated=false\n")
                    .append("player.").append(i).append(".frozen=false\n");
        return b.insert(at, flags).toString();
    }

    @Test
    void aRecordReadsBackAsItWasWritten() {
        CampaignRecord r = record(3, CampaignRecord.Kind.AUTO, 1_700_000_000_000L);
        assertTrue(r.toText().startsWith("format=9\n"));
        assertFalse(r.toText().contains("coop="), "co-op is implicit");
        assertFalse(r.toText().contains(".removed="), "nobody is removed any more");
        assertEquals(r, CampaignRecord.fromText(r.toText()));
        assertEquals("Bob=1", r.player().name(), "a value may hold '='");
    }

    @Test
    void aHandoffIsSavedWithEachSnapshotAndOldSavesStartEmpty() throws IOException {
        CampaignStore store = new CampaignStore(dir.resolve("campaigns"));
        CampaignRecord first = new CampaignRecord(CAMPAIGN_FOR_TESTS, 1, CampaignRecord.Kind.SAVE, 5, 1,
                "first.save", 77, true, " Food = low.\r\nFinish the north wall. ");
        CampaignRecord second = new CampaignRecord(CAMPAIGN_FOR_TESTS, 2, CampaignRecord.Kind.AUTO, 6, 1,
                "second.save", 78, true, "North wall ready. Recruit guards.");
        store.write(first);
        store.write(second);
        assertEquals(List.of(second, first), store.all());
        assertEquals("Food = low. Finish the north wall.", store.all().get(1).handoff());

        CampaignRecord older = CampaignRecord.fromText(asFormat8(first));
        assertEquals("", older.handoff());
        assertEquals(first.campaign(), older.campaign());
    }

    @Test
    void permanentMarkersRoundTripWithEachSaveAndStartEmptyOnOlderSaves() throws IOException {
        MapMarker build = new MapMarker(11, false, 30, 42, MapMarker.Symbol.BUILD, "Bridge = west");
        MapMarker defend = new MapMarker(12, true, 70, 4, MapMarker.Symbol.DEFEND, "North pass");
        List<MapMarker> liveMarkers = new ArrayList<>(List.of(build, defend));
        SaveOrder snapshot = new SaveOrder(1, 10, CampaignRecord.Kind.SAVE, 0, CAMPAIGN_FOR_TESTS, false,
                SaveOrder.NO_QUITTER, "", liveMarkers);
        liveMarkers.removeFirst();

        CampaignStore store = new CampaignStore(dir.resolve("campaigns"));
        CampaignRecord first = new CampaignRecord(snapshot.campaign(), snapshot.number(), snapshot.kind(), 5, 1,
                "first.save", 77, true, snapshot.handoff(), snapshot.markers());
        CampaignRecord second = new CampaignRecord(CAMPAIGN_FOR_TESTS, 2, CampaignRecord.Kind.AUTO, 6, 1,
                "second.save", 78, true, "", liveMarkers);
        store.write(first);
        store.write(second);
        assertEquals(List.of(build, defend), store.all().get(1).markers());
        assertEquals(List.of(defend), store.all().get(0).markers());
        assertEquals(List.of(), CampaignRecord.fromText(asFormat8(first)).markers());
    }

    @Test
    void savedMarkersRejectAnInvalidCountSymbolOrDuplicateId() {
        MapMarker build = new MapMarker(1, false, 1, 2, MapMarker.Symbol.BUILD, "Bridge");
        MapMarker defend = new MapMarker(2, true, 3, 4, MapMarker.Symbol.DEFEND, "Mountain");
        String text = new CampaignRecord(CAMPAIGN_FOR_TESTS, 1, CampaignRecord.Kind.SAVE, 5, 1, "a.save", 77, true,
                "", List.of(build, defend)).toText();

        assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(text.replace("markers=2",
                "markers=" + (MapMarker.MAX_MARKERS + 1))));
        assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(text.replace("symbol=BUILD", "symbol=OTHER")));
        assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(text.replace("marker.1.id=2", "marker.1.id=1")));
    }

    @Test
    void handoffTextIsBoundedAndSafeForTheFontAndRecord() {
        assertEquals("Food is low", HandoffNote.clean(" Food\t\t\n is \uFFFFlo\u007Fw "));
        assertEquals("x".repeat(HandoffNote.MAX_TEXT), HandoffNote.clean("x".repeat(HandoffNote.MAX_TEXT + 1)));
    }

    @Test
    void anOlderNinePlayerRecordRemainsReadableButCannotAddAnotherPlayer() {
        List<Campaign.Player> players = java.util.stream.IntStream.range(0, 9)
                .mapToObj(i -> new Campaign.Player(i + 1, "Player " + i, i)).toList();
        Campaign campaign = new Campaign(7, "Old campaign", 777, "normal", players);
        CampaignRecord record = new CampaignRecord(campaign, 1, CampaignRecord.Kind.SAVE, 5, 0, "a.save", 77, true);
        CampaignRecord loaded = CampaignRecord.fromText(record.toText());
        assertEquals(record, loaded);
        assertThrows(IllegalStateException.class, () -> loaded.campaign().coopJoining(99, "New player", 9));
    }

    /** Spec §11 Saves: a co-op campaign saved by the pre-split build (format 7) still opens. */
    @Test
    void aFormat7CoopRecordLoads() {
        CampaignRecord r = new CampaignRecord(CAMPAIGN_FOR_TESTS, 3, CampaignRecord.Kind.SAVE, 5, 1, "a.save", 77, true);
        CampaignRecord old = CampaignRecord.fromText(asFormat7(r, true));
        assertEquals(r, old, "the same campaign, save and last reports");
        assertEquals(2, old.campaign().players().size());
    }

    /** Spec §11 Saves: a record of the separate-cities version is refused, by name, and never rewritten. */
    @Test
    void aFormat7SeparateCitiesRecordIsRefused() {
        CampaignRecord r = record(3, CampaignRecord.Kind.SAVE, 5);
        String separate = asFormat7(r, false);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(separate));
        assertTrue(e.getMessage().contains("Ann's campaign"), e.getMessage());
        assertTrue(e.getMessage().contains("separate-cities version"), e.getMessage());
    }

    /** A record from before co-op (formats 1 to 6) has no coop key: it is a game of separate cities too. */
    @Test
    void aRecordWithoutTheCoopKeyIsRefused() {
        CampaignRecord r = record(3, CampaignRecord.Kind.SAVE, 5);
        String older = asFormat8(r).replace("format=8", "format=6");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(older));
        assertTrue(e.getMessage().contains("separate-cities version"), e.getMessage());
    }

    /** Spec §5 Titles: a record keeps the campaign's titles setting, and a bad one is refused. */
    @Test
    void theTitlesSettingIsKept() {
        Campaign c = new Campaign(CAMPAIGN_FOR_TESTS.id(), CAMPAIGN_FOR_TESTS.name(), 777, "normal", CAMPAIGN_FOR_TESTS.players(),
                polis.setup.TitlesMode.UNIQUE);
        CampaignRecord r = new CampaignRecord(c, 3, CampaignRecord.Kind.SAVE, 5, 1, "a.save", 77, true);
        assertTrue(r.toText().contains("titles=UNIQUE\n"));
        assertEquals(r, CampaignRecord.fromText(r.toText()));
        assertEquals(polis.setup.TitlesMode.UNIQUE, c.coopJoining(9, "Cid", 5).titles(), "a join keeps the setting");
        assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(r.toText().replace("titles=UNIQUE", "titles=ALL")));
    }

    @Test
    void anUnknownFormatOrABrokenRecordIsRefused() {
        String text = record(1, CampaignRecord.Kind.SAVE, 1).toText();
        assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(text.replace("format=9", "format=10")));
        assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(text.replace("lastReports=false",
                "lastReports=yes")));
        assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(text.replace("\nslot=1\n", "\n")));
        assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(text.replace("\nslot=1\n", "\nslot=5\n")),
                "a slot the campaign doesn't have");
        assertThrows(IllegalArgumentException.class, () -> CampaignRecord.fromText(text.replace("\nplayers=2\n", "\nplayers=3\n")),
                "a player the text doesn't hold");
    }

    @Test
    void theStoreListsNewestFirstFindsAndNumbers() throws IOException {
        CampaignStore store = new CampaignStore(dir.resolve("campaigns"));
        assertTrue(store.all().isEmpty(), "no folder yet");
        assertEquals(1, store.nextNumber(CAMPAIGN_FOR_TESTS.id()));
        store.write(record(1, CampaignRecord.Kind.SAVE, 100));
        store.write(record(2, CampaignRecord.Kind.AUTO, 300));
        store.write(record(3, CampaignRecord.Kind.AUTO, 200));
        Files.writeString(dir.resolve("campaigns").resolve("broken.txt"), "format=1\n");
        assertEquals(List.of(2, 3, 1), store.all().stream().map(CampaignRecord::number).toList());
        assertEquals(1, store.problems().size(), "the broken one, with why");
        assertEquals(4, store.nextNumber(CAMPAIGN_FOR_TESTS.id()));
        assertEquals(1, store.nextNumber(42), "another campaign");
        assertEquals(300, store.find(CAMPAIGN_FOR_TESTS.id(), 2).time());
        assertNull(store.find(CAMPAIGN_FOR_TESTS.id(), 9));
    }

    /** Spec §11 Saves: a separate-cities record stays on disk, its save too, and the screen is told why. */
    @Test
    void aSeparateCitiesRecordStaysAndItsProblemIsNamed() throws IOException {
        CampaignStore store = new CampaignStore(dir.resolve("campaigns"));
        String separate = asFormat7(record(1, CampaignRecord.Kind.SAVE, 100), false);
        Path file = dir.resolve("campaigns").resolve("separate.txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, separate);
        assertTrue(store.all().isEmpty(), "this build doesn't play it");
        assertEquals(1, store.problems().size());
        assertTrue(store.problems().get(0).contains("separate-cities version"), store.problems().get(0));
        assertEquals(separate, Files.readString(file), "the record is left as it is");
    }

    /**
     * SOS-228: Load Saved Lobby lists every save, newest at the top, however many there are: 30 saves of two campaigns,
     * some still in an older version's folder, come back all 30, newest first; two saved in the same millisecond list
     * the higher number first.
     */
    @Test
    void thirtySavesAllListNewestFirst() {
        Campaign other = new Campaign(0x1234L, "Bob's campaign", 5, "normal", CAMPAIGN_FOR_TESTS.players());
        CampaignStore older = new CampaignStore(dir.resolve("old"));
        CampaignStore store = new CampaignStore(dir.resolve("campaigns"), dir.resolve("old"));
        for (int n = 15; n >= 1; n--) { // written newest first, so no listing order comes from the writing
            (n <= 4 ? older : store).write(record(n, n % 3 == 0 ? CampaignRecord.Kind.AUTO : CampaignRecord.Kind.SAVE, 1_000L * n));
            long bobTime = n == 14 ? 15_000 : 1_000L * n + 500; // Bob's 14 in the millisecond of Ann's 15
            store.write(new CampaignRecord(other, n, CampaignRecord.Kind.AUTO, bobTime, 1, "b" + n + ".save", 1, true));
        }
        List<String> listed = store.all().stream().map(r -> (r.campaign().id() == other.id() ? "Bob " : "Ann ") + r.number()).toList();
        assertEquals(30, listed.size(), "every save, not the first few");
        List<String> want = new java.util.ArrayList<>(List.of("Bob 15", "Ann 15", "Bob 14", "Ann 14"));
        for (int n = 13; n >= 1; n--) {
            want.add("Bob " + n);
            want.add("Ann " + n);
        }
        assertEquals(want, listed);
    }

    @Test
    void rotationKeepsTheNewestAutosavesAndEverySave() {
        CampaignStore store = new CampaignStore(dir);
        store.write(record(1, CampaignRecord.Kind.SAVE, 100));
        for (int n = 2; n <= 6; n++)
            store.write(record(n, CampaignRecord.Kind.AUTO, 100 + n));
        List<CampaignRecord> gone = store.rotate(CAMPAIGN_FOR_TESTS.id(), 2, CampaignStore.NO_SAVE);
        assertEquals(List.of(4, 3, 2), gone.stream().map(CampaignRecord::number).toList());
        assertEquals(List.of(6, 5, 1), store.all().stream().map(CampaignRecord::number).toList());
    }

    @Test
    void recorderCopiesSitBesideTheirRecordsAndGoWithThemOrPastTheNewest() throws IOException {
        CampaignStore store = new CampaignStore(dir);
        long id = CAMPAIGN_FOR_TESTS.id();
        Path other = Files.writeString(dir.resolve("abc-1.rec"), "another campaign's");
        for (int n = 1; n <= 5; n++) {
            store.write(record(n, CampaignRecord.Kind.AUTO, 100 + n));
            Files.writeString(store.recorderFile(id, n), "rec " + n);
        }
        assertEquals(dir.resolve("f00dcafe12345678-3.rec"), store.recorderFile(id, 3), "named as its record, .rec");
        assertEquals(5, store.all().size(), "a copy is no record");

        store.rotate(id, 3, CampaignStore.NO_SAVE);
        assertTrue(Files.notExists(store.recorderFile(id, 2)) && Files.notExists(store.recorderFile(id, 1)), "gone with their records");

        assertEquals(1, store.pruneRecorderCopies(id, 2));
        assertTrue(Files.notExists(store.recorderFile(id, 3)));
        assertEquals("rec 5", Files.readString(store.recorderFile(id, 5)));
        assertEquals("rec 4", Files.readString(store.recorderFile(id, 4)));
        assertNotNull(store.find(id, 3), "the record stays");
        assertTrue(Files.exists(other), "another campaign's copies are its own");
        assertEquals(0, store.pruneRecorderCopies(id, 2));
    }

    /**
     * SOS-229: autosaves one PC couldn't make, as many as the slots and more, never rotate out the newest autosave every
     * PC made; it is the one past the newest slots, and the next good one takes its place.
     */
    @Test
    void failedAutosavesNeverRotateOutTheNewestOneEveryPcMade() {
        CampaignStore store = new CampaignStore(dir);
        int good = CampaignStore.NO_SAVE;
        for (int n = 1; n <= 3; n++) { // three good autosaves, 3 slots
            store.write(record(n, CampaignRecord.Kind.AUTO, 100 + n));
            store.rotate(CAMPAIGN_FOR_TESTS.id(), 3, good);
            good = n;
        }
        for (int n = 4; n <= 9; n++) { // six that another PC couldn't make
            store.write(record(n, CampaignRecord.Kind.AUTO, 100 + n));
            store.rotate(CAMPAIGN_FOR_TESTS.id(), 3, good);
        }
        assertEquals(List.of(9, 8, 7, 3), store.all().stream().map(CampaignRecord::number).toList(),
                "the slots hold the failed ones, and save 3 stays: one file more");
        store.write(record(10, CampaignRecord.Kind.AUTO, 110));
        List<CampaignRecord> gone = store.rotate(CAMPAIGN_FOR_TESTS.id(), 3, good);
        assertEquals(List.of(7), gone.stream().map(CampaignRecord::number).toList());
        good = 10;
        store.write(record(11, CampaignRecord.Kind.AUTO, 111));
        gone = store.rotate(CAMPAIGN_FOR_TESTS.id(), 3, good);
        assertEquals(List.of(8, 3), gone.stream().map(CampaignRecord::number).toList(), "a newer good one: the old one goes");
        assertEquals(List.of(11, 10, 9), store.all().stream().map(CampaignRecord::number).toList());
    }
}
