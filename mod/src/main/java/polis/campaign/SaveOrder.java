package polis.campaign;

import java.util.List;

/**
 * The host's order to save the campaign (spec §11, SOS-64): every PC, the host too, holds at {@code step}, saves its
 * own game as save {@code number} and keeps that many autosaves of the campaign ({@code keep}; 0 keeps them all). With
 * {@code exit}, the session ends on every PC once the save is done: a desync's Save and exit (spec §11, SOS-68), or
 * player {@code quitter}'s Quit to menu or Exit (SOS-79). {@code quitter} is {@link #NO_QUITTER} otherwise. Every PC
 * stores the host's {@code handoff} and map {@code markers} as they stood when this save was ordered.
 */
public record SaveOrder(int number, long step, CampaignRecord.Kind kind, int keep, Campaign campaign, boolean exit, int quitter,
        String handoff, List<MapMarker> markers) {

    /** No player quit: a save that plays on, or a desync's Save and exit. */
    public static final int NO_QUITTER = -1;

    public SaveOrder {
        handoff = HandoffNote.clean(handoff);
        markers = MapMarker.snapshot(markers);
        if (number < 1 || step < 0 || keep < 0)
            throw new IllegalArgumentException("Polis: save order " + number + " at step " + step + ", keeping " + keep);
        if (quitter < NO_QUITTER)
            throw new IllegalArgumentException("Polis: save order " + number + " with quitter " + quitter);
    }

    public SaveOrder(int number, long step, CampaignRecord.Kind kind, int keep, Campaign campaign, boolean exit, int quitter) {
        this(number, step, kind, keep, campaign, exit, quitter, "");
    }

    public SaveOrder(int number, long step, CampaignRecord.Kind kind, int keep, Campaign campaign, boolean exit, int quitter,
            String handoff) {
        this(number, step, kind, keep, campaign, exit, quitter, handoff, List.of());
    }

    /** An order no player quit with. */
    public SaveOrder(int number, long step, CampaignRecord.Kind kind, int keep, Campaign campaign, boolean exit) {
        this(number, step, kind, keep, campaign, exit, NO_QUITTER);
    }
}
