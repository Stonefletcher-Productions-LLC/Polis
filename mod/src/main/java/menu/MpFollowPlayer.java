package menu;

import polis.session.CameraViews.Place;
import polis.session.CameraViews.View;
import polis.session.SetupSession;
import view.main.VIEW;
import view.subview.GameWindow;

/** Applies a teammate's advertised view to this PC's camera. No simulation input goes through this class. */
final class MpFollowPlayer {

	private final SetupSession setup;
	private int followed = -1;
	private View applied = View.OFF;
	private View waitingForViewport = View.OFF;
	private int framesUntilCenter;
	private int localX;
	private int localY;
	private int localZoom;

	MpFollowPlayer(SetupSession setup) {
		this.setup = setup;
	}

	int followed() {
		return followed;
	}

	boolean available() {
		return MpMapTarget.available(setup);
	}

	boolean canView(int playerId) {
		return available() && camera(playerId) != View.OFF;
	}

	boolean view(int playerId, boolean follow) {
		if (!available())
			return false;
		View target = camera(playerId);
		if (target == View.OFF)
			return false;
		stop();
		followed = follow ? playerId : -1;
		moveTo(target);
		return true;
	}

	void stop() {
		followed = -1;
		applied = View.OFF;
		waitingForViewport = View.OFF;
	}

	void update() {
		Place place = Place.OFF;
		if (available())
			place = VIEW.world().isActive() ? Place.WORLD : Place.CITY;

		if (waitingForViewport != View.OFF) {
			if (place != waitingForViewport.place())
				stop();
			else if (framesUntilCenter > 0)
				return;
			else {
				View waiting = waitingForViewport;
				waitingForViewport = View.OFF;
				moveTo(waiting);
			}
		}
		if (followed >= 0) {
			View target = camera(followed);
			if (target == View.OFF || place != applied.place() || movedLocally(window(place)))
				stop();
			else if (!target.equals(applied))
				moveTo(target);
		}
		// A follower has no independent camera to share. This also prevents follow loops.
		if (followed >= 0 || waitingForViewport != View.OFF || place == Place.OFF) {
			setup.camera(Place.OFF, 0, 0, 0);
		} else {
			GameWindow current = window(place);
			setup.camera(place, current.pixels().cX(), current.pixels().cY(), current.zoomout());
		}
	}

	/** Vanilla lays out each map's UI and crops its viewport after the session panel renders. */
	void renderFrame() {
		if (framesUntilCenter > 0)
			framesUntilCenter--;
	}

	private View camera(int playerId) {
		return setup.cameras().of(playerId, System.nanoTime());
	}

	private boolean movedLocally(GameWindow current) {
		return current.zoomout() != localZoom || current.pixels().cX() != localX || current.pixels().cY() != localY;
	}

	private void moveTo(View target) {
		if (target.place() == Place.WORLD && !VIEW.world().isActive()) {
			VIEW.world().activate();
			waitForViewport(target);
			return;
		}
		if (target.place() == Place.CITY && !VIEW.s().isActive()) {
			VIEW.s().activate();
			waitForViewport(target);
			return;
		}
		GameWindow camera = window(target.place());
		int zoom = Math.min(camera.zoomoutmax(), target.zoom());
		if (camera.zoomout() != zoom)
			camera.setZoomout(zoom);
		camera.centerAt(target.x(), target.y());
		applied = target;
		localZoom = camera.zoomout();
		localX = camera.pixels().cX();
		localY = camera.pixels().cY();
	}

	private void waitForViewport(View target) {
		waitingForViewport = target;
		// The first render initializes the map; allow its next layout to settle before centering.
		framesUntilCenter = 2;
	}

	private static GameWindow window(Place place) {
		return place == Place.WORLD ? VIEW.world().window : VIEW.s().getWindow();
	}
}
