package menu;

import sosdet.Notice;
import polis.game.EnginePlay;
import polis.lobby.LobbyPlayer;
import polis.session.SetupSession;

/**
 * Polis: the engine's events as chat lines (spec §12, SOS-110). Every PC gets them at the same step in the same order;
 * a tariff tells only the player it is set on. English only. Once per frame from {@link MpPlay}, between steps.
 */
final class MpNotices {

	private final SetupSession setup;
	private final EnginePlay engine;

	MpNotices(SetupSession setup, EnginePlay engine) {
		this.setup = setup;
		this.engine = engine;
	}

	void frame() {
		Notice n;
		while ((n = engine.noticeTake()) != null) {
			String text = text(n);
			if (text != null)
				setup.chat().notice(text);
		}
	}

	/** The player in {@code slot}, by the name the chat shows them with: two realms can share a name. */
	String name(int slot) {
		for (LobbyPlayer p : setup.players())
			if (setup.factions().slotOf(p.id()) == slot)
				return p.name();
		return engine.factionName(slot);
	}

	/** What {@code n} says on this PC; null when it isn't for this player. */
	private String text(Notice n) {
		String a = name(n.first());
		String b = name(n.second());
		return switch (n.kind()) {
			case Notice.SIEGE -> "The capital of " + a + " is under siege.";
			case Notice.ASSAULT -> a + " is assaulting the capital of " + b + ".";
			case Notice.BATTLE -> a + " and " + b + " are fighting a battle.";
			case Notice.SPEED_VOTE -> a + " voted for speed " + n.value() + "x.";
			case Notice.ARMY_LEFT -> a + " retreated from the battle.";
			case Notice.SALLY_EMPTY -> n.first() == setup.factions().humanSlotOf(setup.localPlayerId())
					? "Nobody sallies out: no soldiers stand in your capital or within 4 tiles of it." : null;
			default -> throw new IllegalArgumentException("Polis: a notice of kind " + n.kind());
		};
	}
}
