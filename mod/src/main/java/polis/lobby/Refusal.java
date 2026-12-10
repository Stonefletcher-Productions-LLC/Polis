package polis.lobby;

/**
 * Why a host turned a joining player away. Sent as its ordinal, so only append: never delete or reorder an entry, even
 * one no code sends any more (the co-op split left several dead).
 */
public enum Refusal {
    WRONG_VERSION("The host runs another version of the mod."),
    FULL("The lobby is full."),
    STARTED("The game has already started."),
    /** Dead since the co-op split: a lobby resumes no campaign. */
    NOT_IN_CAMPAIGN("You aren't a player of the campaign this lobby resumes."),
    ALREADY_JOINED("A PC with your player key is already in the lobby. If one PC's profile was copied from the other, delete"
            + " polis\\lobby.properties (an older version's: saves\\profile\\SOSGSGMP-lobby.properties) on one of them: it gets a new key."),
    /** Dead since the co-op split: nobody is removed or frozen. */
    REMOVED("The host removed you from this campaign. You can join it again as a new player while its game is running."),
    TOO_SLOW("Your PC couldn't keep up with the game, so the host dropped it. You can come back to watch at the next resume."),
    WRONG_GAME("Your Songs of Syx isn't the host's build. Everyone needs the same build of the game."),
    WRONG_ENGINE("Your SOSDET isn't the host's build. Everyone needs the same one: let Steam finish updating, then restart the game."),
    WRONG_MOD("Your Polis isn't the host's build. Everyone needs the same one: let Steam finish updating, then restart the game."),
    WRONG_FILES("Your game files or mods aren't the host's. Everyone needs the same game and the same mods, in the same order."),
    /** A running game's host pressed Refuse. */
    DECLINED("The host turned down your request to join."),
    /** Dead since the co-op split: a join takes only a PC number. */
    NO_ROOM("The map has no room for another player's city-state."),
    /** A running game: another player is joining now. */
    JOIN_BUSY("Another player is joining the game right now. Try again in a minute."),
    /** Dead since the co-op split: nobody is frozen. */
    FROZEN("You are frozen in this campaign. Join its game once it is running to come back."),
    /** Dead since the co-op split: nobody is eliminated. */
    ELIMINATED("You were eliminated in this campaign. You can come back to watch when it is resumed."),
    /** A running game: no room for another entry in the campaign, the players who left included (owner, 2026-11-17). */
    GAME_FULL("The game is full: the campaign has room for " + LobbySettings.MAX_PLAYERS
            + " players, those who left included."),
    /** Co-op (spec §5 Co-op): this PC went silent or stopped keeping up, and the shared city played on without it. */
    DROPPED("Your PC lost the connection to the game or stopped keeping up, so the host dropped it and the city plays on."
            + " Join the game again while it runs."),
    /** Co-op: this PC's game kept getting out of step with the host's. */
    OUT_OF_SYNC("Your game kept getting out of step with the host's, so the host dropped it and the city plays on. Join the"
            + " game again while it runs.");

    public final String text;

    Refusal(String text) {
        this.text = text;
    }
}
