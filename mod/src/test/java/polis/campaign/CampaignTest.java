package polis.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import polis.setup.TitlesMode;

class CampaignTest {

    private static final Campaign JAMTOPIA = new Campaign(7, "Jamtopia", 3, "normal",
            List.of(new Campaign.Player(10, "Ann", 0), new Campaign.Player(11, "Bob", 1), new Campaign.Player(12, "Cid", 2)),
            TitlesMode.NONE);

    /** Spec §5 Co-op: a player of the campaign who joins its running game again takes their new PC; anyone else is added. */
    @Test
    void aCoopJoinMovesAReturningPlayerToTheirNewPcAndAddsANewOne() {
        Campaign back = JAMTOPIA.coopJoining(12, "Cid", 3);
        assertEquals(List.of(new Campaign.Player(10, "Ann", 0), new Campaign.Player(11, "Bob", 1), new Campaign.Player(12, "Cid", 3)),
                back.players());
        Campaign added = back.coopJoining(13, "Dan", 4);
        assertEquals(new Campaign.Player(13, "Dan", 4), added.players().get(3));
        assertEquals(JAMTOPIA.id(), added.id());
        assertEquals("Jamtopia", added.name());
    }

    /** A campaign lists one entry per key and per slot. */
    @Test
    void aCampaignHasOneEntryPerKeyAndSlot() {
        assertThrows(IllegalArgumentException.class, () -> new Campaign(1, "x", 1, "normal",
                List.of(new Campaign.Player(1, "A", 0), new Campaign.Player(1, "B", 1))), "two players with one key");
        assertThrows(IllegalArgumentException.class, () -> new Campaign(1, "x", 1, "normal",
                List.of(new Campaign.Player(1, "A", 0), new Campaign.Player(2, "B", 0))), "two players in one slot");
        assertThrows(IllegalArgumentException.class, () -> new Campaign(1, "x", 1, "normal",
                List.of(new Campaign.Player(1, "A", 0))), "a campaign needs two players");
    }

    /** Spec §11 Saves: a record names a player of its campaign, by slot. */
    @Test
    void aRecordNeedsASlotTheCampaignHas() {
        assertThrows(IllegalArgumentException.class, () -> new CampaignRecord(JAMTOPIA, 1, CampaignRecord.Kind.SAVE, 1, 5,
                "a.save", 0, false), "no player in slot 5");
        CampaignRecord r = new CampaignRecord(JAMTOPIA, 1, CampaignRecord.Kind.SAVE, 1, 2, "a.save", 0, false);
        assertEquals("Cid", r.player().name());
    }
}
