package polis.session;

import java.util.List;

import polis.campaign.Campaign;
import polis.campaign.HandoffNote;
import polis.campaign.MapMarker;

/**
 * The game save a co-op lobby starts from (spec §5 Co-op), on the host only: the save file's bytes, which every PC gets
 * at the start and loads, and the campaign it continues; or no campaign for a game save of its own (a single player
 * one, say), which starts a new campaign.
 */
public final class CoopSave {

    private final byte[] save;
    private final Campaign campaign;
    private final String handoff;
    private final List<MapMarker> markers;

    /** {@code campaign}: the campaign {@code save} is a save of, or null. */
    public CoopSave(byte[] save, Campaign campaign) {
        this(save, campaign, "");
    }

    public CoopSave(byte[] save, Campaign campaign, String handoff) {
        this(save, campaign, handoff, List.of());
    }

    public CoopSave(byte[] save, Campaign campaign, String handoff, List<MapMarker> markers) {
        if (save == null || save.length == 0)
            throw new IllegalArgumentException("Polis: co-op from an empty save");
        this.save = save.clone();
        this.campaign = campaign;
        this.handoff = HandoffNote.clean(handoff);
        this.markers = MapMarker.snapshot(markers);
    }

    /** The save file's bytes. */
    public byte[] save() {
        return save.clone();
    }

    /** The campaign the save continues, or null for a new campaign. */
    public Campaign campaign() {
        return campaign;
    }

    /** The note from the selected save, or empty for a new campaign. */
    public String handoff() {
        return handoff;
    }

    /** The permanent markers from the selected save, or empty for a new campaign. */
    public List<MapMarker> markers() {
        return markers;
    }
}
