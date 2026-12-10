package menu;

import init.constant.C;
import init.sprite.SPRITES;
import snake2d.MButt;
import snake2d.Renderer;
import snake2d.util.datatypes.COORDINATE;
import snake2d.util.gui.GuiSection;
import snake2d.util.sprite.SPRITE;
import polis.session.Chat;
import polis.session.SetupSession;
import util.gui.misc.GBox;
import util.gui.panel.GPanel;
import polis.game.CoopChrome;
import view.interrupter.Interrupter;
import view.main.VIEW;

/**
 * Polis: the chat's box in the running game and the setup (spec §12, SOS-110): movable by its title bar, and the top
 * bar's button collapses and expands it. Like the multiplayer panel it stays on top of every view and never hides
 * others. A load rebuilds the view, so this is made again after each one; the lines and the box's place live in the
 * session's {@link Chat}.
 */
public final class MpChat extends Interrupter implements MpPanelButton.Panel {

	private static final int WIDTH = 460;
	private static final int ROWS = 8;
	private static final int MARGIN = 16;

	private final Chat chat;
	private final MpChatBox box;
	private final GuiSection section = new GuiSection();
	private final MpDrag drag = new MpDrag();
	private final GPanel panel;
	private boolean setupCollapsed;

	/** Shows the box in this view; call after every load, as the view is new. */
	public static void show(SetupSession setup) {
		show(setup, false);
	}

	/** World setup has panels across the screen. Keep chat available through its toggle without covering those panels. */
	public static void showInWorldSetup(SetupSession setup) {
		show(setup, true);
	}

	private static void show(SetupSession setup, boolean setupCollapsed) {
		MpChat box = new MpChat(setup, setupCollapsed);
		box.show(VIEW.inters().manager);
		MpPanelButton.installChat(box);
		MpPanelButton.showWhereNoTopBar();
	}

	private MpChat(SetupSession setup, boolean setupCollapsed) {
		super("POLIS_CHAT", true, true, false);
		chat = setup.chat();
		this.setupCollapsed = setupCollapsed;
		box = new MpChatBox(WIDTH, ROWS, setup::say);
		box.show(chat);
		panel = CoopChrome.panel(box.body().width(), box.body().height(), "Chat");
		panel.setCloseAction(this::toggle); // the X in the corner, as vanilla's windows have (SOS-201)
		panel.inner().set(box);
		section.add(panel);
		section.add(box);
		if (chat.boxX() >= 0)
			section.body().moveX1Y1(chat.boxX(), chat.boxY());
		else {
			// Vanilla centers the construction toolbar along the bottom edge.
			SPRITE toolbar = SPRITES.specials().lowerPanel();
			int bottom = C.HEIGHT() - MARGIN;
			if (MARGIN + section.body().width() + MARGIN > (C.WIDTH() - toolbar.width()) / 2)
				bottom -= toolbar.height();
			section.body().moveX1(MARGIN).moveY2(bottom);
		}
		MpDrag.frame(panel, box);
	}

	@Override
	public boolean shown() {
		return !setupCollapsed && !chat.boxHidden();
	}

	@Override
	public void toggle() {
		if (setupCollapsed) {
			setupCollapsed = false;
			chat.boxHidden(false);
		} else {
			chat.boxHidden(!chat.boxHidden());
		}
		drag.drop();
	}

	@Override
	protected boolean hover(COORDINATE mCoo, boolean mouseHasMoved) {
		if (!shown())
			return false;
		// the whole box, its title bar too, takes the mouse: a press there drags it
		return section.hover(mCoo) || section.body().holdsPoint(mCoo.x(), mCoo.y());
	}

	@Override
	protected void mouseClick(MButt button) {
		if (button != MButt.LEFT || panel.hoveredIs()) // the X closes it in its own hover
			return;
		if (!drag.grab(section, box, VIEW.mouse().x(), VIEW.mouse().y()))
			section.click();
	}

	@Override
	protected void hoverTimer(GBox text) {
		section.hoverInfoGet(text);
	}

	@Override
	protected boolean render(Renderer r, float ds) {
		if (!shown())
			return true;
		if (drag.follow(section, VIEW.mouse().x(), VIEW.mouse().y())) {
			MpDrag.frame(panel, box);
			chat.boxAt(section.body().x1(), section.body().y1());
		}
		section.render(r, ds);
		return true;
	}

	@Override
	protected boolean update(float ds) {
		if (shown())
			box.wheel();
		return true;
	}
}
