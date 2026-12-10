package menu;

import snake2d.util.gui.GuiSection;
import polis.session.MapPings;
import polis.session.MapPings.Ping;
import polis.session.SetupSession;
import util.gui.misc.GButt;

/** Polis's one-shot map tool and the multiplayer panel's ping controls. */
final class MpMapPing {

	private final SetupSession setup;
	private final GuiSection controls = new GuiSection();
	private final MpChatField labelField;
	private final GButt.ButtPanel place;
	private final GButt.ButtPanel jump;
	private final MpMapTarget target;

	MpMapPing(SetupSession setup) {
		this.setup = setup;
		target = new MpMapTarget(setup);
		labelField = new MpChatField(180, MapPings.MAX_LABEL, "Optional ping label", this::arm);
		place = new GButt.ButtPanel("Ping") {
			@Override
			protected void clickA() {
				if (target.armed(MpMapTarget.Use.PING))
					cancel();
				else
					arm(labelField.text());
			}
		}.setDim(64);
		place.hoverInfoSet("Click a city or world tile to send a ping. Right-click to cancel.");
		jump = new GButt.ButtPanel("Go to ping") {
			@Override
			protected void clickA() {
				goToLatest();
			}
		}.setDim(110);
		jump.hoverInfoSet("Center your camera on the latest active ping.");
		controls.add(labelField);
		controls.addRightC(8, place);
		controls.addRightC(8, jump);
	}

	GuiSection controls() {
		return controls;
	}

	MpMapTarget target() {
		return target;
	}

	void refresh() {
		setup.mapPings().expire(System.nanoTime());
		boolean playingMap = MpMapTarget.available(setup);
		labelField.activeSet(playingMap);
		place.activeSet(playingMap);
		place.selectedSet(target.armed(MpMapTarget.Use.PING));
		jump.activeSet(playingMap && setup.mapPings().latest() != null);
	}

	void cancel() {
		target.cancel();
		labelField.unfocus();
	}

	private void arm(String text) {
		labelField.unfocus();
		target.arm(MpMapTarget.Use.PING, "Click a tile to ping. Right-click to cancel.", tile -> {
			setup.ping(tile.world(), tile.x(), tile.y(), text);
			labelField.set("");
		});
	}

	private void goToLatest() {
		if (!MpMapTarget.available(setup))
			return;
		setup.mapPings().expire(System.nanoTime());
		Ping ping = setup.mapPings().latest();
		if (ping == null)
			return;
		cancel();
		MpMapTarget.goTo(ping.world(), ping.x(), ping.y());
	}
}
