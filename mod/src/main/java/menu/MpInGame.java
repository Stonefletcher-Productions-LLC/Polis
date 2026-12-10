package menu;

import sosdet.Engine;

/**
 * Polis: whether a multiplayer game runs on this PC, for the hooks that change vanilla's behaviour only in one (spec §1).
 * The two callers are hook M10 (no Resettle, SOS-123) and hook M14 (a city division draws only while mustered, SOS-211).
 */
public final class MpInGame {

	private MpInGame() {
	}

	/** A multiplayer game runs, so vanilla's single-player offers are off. */
	public static boolean inGame() {
		return Engine.active();
	}
}
