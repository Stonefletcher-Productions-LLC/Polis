package polis.session;

import polis.campaign.Campaign;

/**
 * The game save a co-op lobby starts from (spec §5 Co-op), on the host only: the save file's bytes, which every PC gets
 * at the start and loads, and the campaign it continues; or no campaign for a game save of its own (a single player
 * one, say), which starts a new campaign.
 */
public final class CoopSave {

    private final byte[] save;
    private final Campaign campaign;

    /** {@code campaign}: the campaign {@code save} is a save of, or null. */
    public CoopSave(byte[] save, Campaign campaign) {
        if (save == null || save.length == 0)
            throw new IllegalArgumentException("Polis: co-op from an empty save");
        this.save = save.clone();
        this.campaign = campaign;
    }

    /** The save file's bytes. */
    public byte[] save() {
        return save.clone();
    }

    /** The campaign the save continues, or null for a new campaign. */
    public Campaign campaign() {
        return campaign;
    }
}
