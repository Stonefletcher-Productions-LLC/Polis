package menu;

import game.GAME;
import snake2d.CORE;
import snake2d.util.misc.ACTION;
import polis.campaign.CampaignRecord;
import polis.campaign.SaveOrder;
import polis.game.EnginePlay;
import polis.game.WorldSetupAdapter;
import polis.lobby.LobbyPlayer;
import polis.session.SetupSession;
import util.gui.misc.GButt;
import view.main.VIEW;

/**
 * Polis: the escape menu's Save Campaign, Quit to menu and Exit (spec §11 Saving, SOS-79; docs/archive/escape-save.md),
 * and every save that ends the session: a player's quit and a desync's Save and exit (SOS-68). A host's quit saves the
 * campaign on every PC first; a joining player leaves at once, and the city plays on (spec §5 Co-op). Once the save is
 * done, the session ends on every PC; the player who quit goes to the main menu or closes the game, the others see why it
 * ended. Once per frame from {@link MpPlay}, between steps.
 */
final class MpExit implements MpEscapeMenu.Actions {

	private final SetupSession setup;
	private final EnginePlay engine;
	private final WorldSetupAdapter game;
	private final MpSaves saves;
	private final MpLog log;
	private final MpReports reports;
	/** This PC's player chose to quit, and the save that ends the session is asked for or under way. */
	private boolean quitting;
	/** What this PC does once its player's quit ends the session: close the game, or go to the main menu. */
	private boolean exitGame;
	/** Host: the player whose quit waits for a save to start; NO_QUITTER when none. */
	private int pendingQuitter = SaveOrder.NO_QUITTER;
	/** After a save that ended the session: its outcome, empty when every PC saved; null before. */
	private String outcome;

	MpExit(SetupSession setup, EnginePlay engine, WorldSetupAdapter game, MpSaves saves, MpLog log, MpReports reports) {
		this.setup = setup;
		this.engine = engine;
		this.game = game;
		this.saves = saves;
		this.log = log;
		this.reports = reports;
	}

	/** Once per frame while playing, even after the session closed: a save that ends it ends it on every PC. */
	void frame() {
		if (outcome != null)
			return;
		if (saves.exited() != null) {
			end(saves.exited(), saves.exitedQuitter());
			return;
		}
		if (setup.closed())
			return;
		if (setup.isHost()) {
			int asked = setup.takeQuitAsk();
			if (asked >= 0 && pendingQuitter == SaveOrder.NO_QUITTER && !saves.exiting()) {
				pendingQuitter = asked;
				log.line(name(asked) + " asked to quit: the campaign is saved, then the session ends");
			}
			if (pendingQuitter != SaveOrder.NO_QUITTER && saves.canSaveToExit()) {
				saves.saveAndExit(pendingQuitter);
				pendingQuitter = SaveOrder.NO_QUITTER;
			}
		}
		if ((saves.exiting() || quitting) && engine.desyncHold() == null && !VIEW.inters().fullScreen.isActivated())
			MpPrompt.show(saves.exiting() ? "Saving the campaign. The session ends once every player has saved."
					: "Waiting for the host to save the campaign. The session ends once every player has saved.");
	}

	/** A joining PC's column has Leave the game, where nothing freezes (spec §5 Co-op). */
	@Override
	public boolean leaveOffered() {
		return !setup.isHost();
	}

	@Override
	public CharSequence leaveLabel() {
		return "leave the game";
	}

	@Override
	public CharSequence leaveInfo() {
		return COOP_LEAVE_INFO;
	}

	/** Under co-op's Leave the game. */
	private static final String COOP_LEAVE_INFO = "The others play on in the city. You can join again while the game runs.";

	@Override
	public CharSequence leaveRefusal() {
		if (setup.isHost())
			return "The host can't leave: Quit saves the campaign and ends the session.";
		if (!setup.playing() || setup.closed() || outcome != null)
			return "The game isn't running.";
		if (quitting || saves.saving())
			return "A campaign save is under way.";
		return null;
	}

	@Override
	public void leave() {
		if (leaveRefusal() != null)
			return;
		confirm(COOP_LEAVE_QUESTION, () -> leave(false));
	}

	@Override
	public CharSequence saveRefusal() {
		return saves.saveRefusal();
	}

	@Override
	public void save() {
		saves.saveNow(CampaignRecord.Kind.SAVE);
	}

	@Override
	public void quit(boolean exitGame) {
		if (outcome != null || setup.closed()) {
			leave(exitGame); // nothing left to save
			return;
		}
		if (quitting || saves.exiting())
			return; // already on its way out
		if (!setup.playing()) {
			confirm(setup.isHost() ? "Leave and end the setup for every player?" : "Leave the setup? The others go on without you.",
					() -> leave(exitGame));
			return;
		}
		if (!setup.isHost()) { // co-op: the city plays on without this PC (spec §5 Co-op)
			confirm(COOP_LEAVE_QUESTION, () -> leave(exitGame));
			return;
		}
		String refusal = saves.saveRefusal();
		if (refusal != null && !saves.saving()) {
			confirm(refusal + " End the session for every player without saving? The last save resumes it.", () -> leave(exitGame));
			return;
		}
		confirm("Save the campaign and end the session for every player?", () -> quitConfirmed(exitGame));
	}

	/** Co-op's question at a joining player's Leave, Quit to menu or Exit. */
	private static final String COOP_LEAVE_QUESTION = "Leave the game? The others play on in the city, and you can join again"
			+ " while the game runs.";

	/**
	 * The player confirmed: the host's save is ordered as soon as one can start, or asked of the host; in co-op a
	 * joining PC leaves at once, and the others play on. Test tooling calls it too.
	 */
	void quitConfirmed(boolean exitGame) {
		if (quitting || saves.exiting() || setup.closed())
			return;
		if (!setup.isHost() && setup.playing()) {
			leave(exitGame);
			return;
		}
		quitting = true;
		this.exitGame = exitGame;
		log.line("this player quits (" + (exitGame ? "exit" : "to the menu") + "): the campaign is saved, then the session ends");
		if (setup.isHost())
			pendingQuitter = setup.localPlayerId();
		else
			setup.askQuit();
	}

	private static void confirm(String question, ACTION yes) {
		VIEW.inters().yesNo.activate(question, yes, ACTION.NOP, true);
	}

	/** Without a save: the host ends the session for every player, a joining PC drops out of it (in co-op, as it should). */
	private void leave(boolean exitGame) {
		log.line(!setup.isHost() ? "this player left the co-op game; the others play on"
				: "this player left without a campaign save");
		if (!setup.closed()) {
			reports.flush("this player's leave"); // ahead of the Leave: the host has this PC's last lines before it drops it
			setup.leave();
		}
		game.endSession();
		go(exitGame);
	}

	private static void go(boolean exitGame) {
		if (exitGame)
			CORE.annihilate();
		else
			CORE.setCurrentState(Menu::make);
	}

	/** Every PC, once the campaign save that ends the session is done: ends the session and the engine, and says why. */
	private void end(String outcome, int quitter) {
		this.outcome = outcome;
		if (!setup.closed())
			setup.leave();
		game.endSession();
		GAME.SPEED.speedSet(0);
		boolean mine = quitting && quitter == setup.localPlayerId();
		if (mine && outcome.isEmpty()) {
			go(exitGame);
			return;
		}
		String why = quitter == SaveOrder.NO_QUITTER ? "The host chose Save and exit after a world desync."
				: mine ? "You quit the game." : name(quitter) + " quit the game.";
		MpPrompt.show(why + "\n"
				+ (outcome.isEmpty() ? "The campaign is saved; Load Saved Lobby resumes it." : "The campaign save: " + outcome)
				+ "\nThe session has ended.", new GButt.ButtPanel(mine && exitGame ? "Exit" : "Main menu") {
					@Override
					protected void clickA() {
						go(mine && exitGame);
					}
				});
	}

	private String name(int playerId) {
		for (LobbyPlayer p : setup.players())
			if (p.id() == playerId)
				return p.name();
		return "A player";
	}

	/** A joining PC about to leave by other means (test tooling's end): everything its reports hold goes first. */
	void flushReports(String why) {
		reports.flush(why);
	}

	/** After a save that ended the session: its outcome, empty when every PC saved; null before. */
	String outcome() {
		return outcome;
	}
}
