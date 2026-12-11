package menu;

import java.util.List;

import game.faction.FACTIONS;
import game.faction.Faction;
import game.faction.player.Player;
import init.constant.C;
import init.sprite.UI.UI;
import polis.campaign.MapMarker;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.color.ColorImp;
import snake2d.util.datatypes.RECTANGLE;
import polis.lobby.LobbyPlayer;
import polis.lobby.LobbySettings;
import polis.session.Cursors;
import polis.session.MapPings;
import polis.session.MapPings.Ping;
import polis.session.SetupSession;
import snake2d.util.sprite.text.Font;
import util.gui.panel.GFrame;
import view.main.VIEW;
import view.subview.GameWindow;
import world.WORLD;
import world.WorldMinimap;

/**
 * Polis: the other players' cursors (spec §5 "Other players' cursors", §12): on the setup's location screen, the
 * game's world view and a city, the owner's and its viewers' alike (SOS-58). Each frame it sends this PC's cursor (on
 * its place when the mouse is over that map's window) and draws every other player's on the same place: an arrow like
 * the system's, filled with the player's banner foreground, and their name beside it, bold (owner, 2026-11-19). Before
 * a player has a faction the colour is the lobby's: the n-th player of the lobby has the n-th colour, the same on
 * every PC. Per frame it allocates nothing; the names and slots are rebuilt when the session changes.
 */
public final class MpCursors {

	private static final COLOR[] COLORS = {
			new ColorImp(230, 60, 60), new ColorImp(60, 140, 240), new ColorImp(60, 200, 90), new ColorImp(240, 200, 40),
			new ColorImp(200, 80, 220), new ColorImp(40, 210, 210), new ColorImp(250, 140, 40), new ColorImp(240, 240, 240),
			new ColorImp(150, 100, 60), new ColorImp(120, 120, 250), new ColorImp(160, 230, 60), new ColorImp(250, 120, 170),
			new ColorImp(90, 160, 120), new ColorImp(200, 200, 120), new ColorImp(130, 130, 130), new ColorImp(30, 90, 160) };
	private static final int MINIMAP_ARM = 4;
	/** The arrow, its tip at the top left: 'X' its outline, '.' its fill. */
	private static final String[] ARROW = {
			"X",
			"XX",
			"X.X",
			"X..X",
			"X...X",
			"X....X",
			"X.....X",
			"X......X",
			"X.......X",
			"X........X",
			"X.....XXXXX",
			"X..X..X",
			"X.X X..X",
			"XX  X..X",
			"X    X..X",
			"     X..X",
			"      XX" };
	/** Screen pixels per pixel of {@link #ARROW}. */
	private static final int ARROW_SCALE = 2;
	private static final int NAME_X = 10 * ARROW_SCALE;
	private static final int NAME_Y = 12 * ARROW_SCALE;
	/** Pixels between the letters of a cursor's name (owner, 2026-11-19). */
	private static final int LETTER_GAP = 3;

	/** The n-th player's colour, on cursors and in the chat. */
	static COLOR colour(int n) {
		return COLORS[n % COLORS.length];
	}

	private final SetupSession setup;
	/** A GUI preview has no mouse to move: the cursor stays at the window's centre, for the screenshots. */
	private final boolean pinned = MpAutopilot.previewing();
	private final String[] names = new String[LobbySettings.MAX_PLAYERS];
	private final int[] nameIds = new int[LobbySettings.MAX_PLAYERS];
	private final int[] colorOf = new int[LobbySettings.MAX_PLAYERS];
	/** Each named player's faction slot, -1 before the world gives them one. */
	private final int[] slotOf = new int[LobbySettings.MAX_PLAYERS];
	private int named;
	private int namedChanges = -1;

	public MpCursors(SetupSession setup) {
		this.setup = setup;
	}

	/**
	 * Sends this PC's cursor: on {@code place} ({@link Cursors}) when the mouse is inside {@code window}'s view, else
	 * off. {@code window} may be null with {@link Cursors#OFF}.
	 */
	public void send(GameWindow window, int place) {
		if (setup.closed())
			return;
		if (pinned && place != Cursors.OFF) {
			setup.cursor(place, window.pixels().cX(), window.pixels().cY());
			return;
		}
		boolean in = place != Cursors.OFF && window.view().holdsPoint(VIEW.mouse().x(), VIEW.mouse().y());
		setup.cursor(in ? place : Cursors.OFF, in ? window.pixel().x() : 0, in ? window.pixel().y() : 0);
	}

	/** Draws every other player's cursor on {@code place} that is inside {@code window}'s view, on screen. */
	public void render(SPRITE_RENDERER r, GameWindow window, int place) {
		if (setup.changes() != namedChanges)
			names();
		Cursors c = setup.cursors();
		int zoom = window.zoomout();
		for (int i = 0; i < c.count(); i++) {
			if (c.place(i) != place)
				continue;
			int x = window.view().x1() + ((c.x(i) - window.pixels().x1()) >> zoom);
			int y = window.view().y1() + ((c.y(i) - window.pixels().y1()) >> zoom);
			if (!window.view().holdsPoint(x, y))
				continue;
			int n = nameIndex(c.playerId(i));
			COLOR color = n < 0 ? COLOR.WHITE100 : fill(n);
			arrow(r, color, x, y);
			if (n >= 0)
				name(r, names[n], color, x + NAME_X, y + NAME_Y);
		}
		if (setup.playing() && (place == Cursors.WORLD || VIEW.s().isActive())) {
			renderMarkers(r, window, place == Cursors.WORLD);
			renderPings(r, window, place == Cursors.WORLD);
		}
	}

	private void renderMarkers(SPRITE_RENDERER r, GameWindow window, boolean world) {
		// At 32 or more screen pixels per tile, show all labels. At wider zooms reveal only the nearest hovered symbol.
		boolean closeZoom = window.zoomout() <= 1;
		int mx = VIEW.mouse().x();
		int my = VIEW.mouse().y();
		MapMarker hovered = null;
		int hoverX = 0;
		int hoverY = 0;
		int nearest = 11;
		List<MapMarker> markers = setup.markers();
		for (int i = 0; i < markers.size(); i++) {
			MapMarker marker = markers.get(i);
			if (marker.world() != world)
				continue;
			int x = screenX(window, marker.x());
			int y = screenY(window, marker.y());
			if (!window.view().holdsPoint(x, y))
				continue;
			MpMarkerSymbols.draw(r, marker.symbol(), x, y, 2);
			if (closeZoom) {
				mapLabel(r, window.view(), marker.label(), MpMarkerSymbols.color(marker.symbol()), x, y);
			} else {
				int distance = Math.max(Math.abs(mx - x), Math.abs(my - y));
				if (distance < nearest) {
					nearest = distance;
					hovered = marker;
					hoverX = x;
					hoverY = y;
				}
			}
		}
		if (hovered != null) {
			String caption = hovered.label().isEmpty() ? MpMarkerSymbols.name(hovered.symbol()) : hovered.label();
			mapLabel(r, window.view(), caption, MpMarkerSymbols.color(hovered.symbol()), hoverX, hoverY);
		}
	}

	private void renderPings(SPRITE_RENDERER r, GameWindow window, boolean world) {
		MapPings pings = setup.mapPings();
		for (int i = 0; i < pings.count(); i++) {
			Ping ping = pings.get(i);
			if (ping.world() != world)
				continue;
			int x = screenX(window, ping.x());
			int y = screenY(window, ping.y());
			if (!window.view().holdsPoint(x, y))
				continue;
			COLOR color = pingColour(ping.playerId());
			pingMark(r, color, x, y, 8);
			int n = nameIndex(ping.playerId());
			String caption = ping.label().isEmpty() && n >= 0 ? names[n] : ping.label();
			mapLabel(r, window.view(), caption, color, x, y);
		}
	}

	private static int screenX(GameWindow window, int tile) {
		return window.view().x1() + ((tileCenter(tile) - window.pixels().x1()) >> window.zoomout());
	}

	private static int screenY(GameWindow window, int tile) {
		return window.view().y1() + ((tileCenter(tile) - window.pixels().y1()) >> window.zoomout());
	}

	private static void mapLabel(SPRITE_RENDERER r, RECTANGLE view, String caption, COLOR color, int x, int y) {
		if (caption.isEmpty())
			return;
		Font font = UI.FONT().M;
		int captionWidth = font.width(caption);
		int left = Math.max(view.x1(), Math.min(x - captionWidth / 2, view.x2() - captionWidth));
		int top = y - font.height() - 11;
		if (top < view.y1())
			top = y + 11;
		int width = view.x2() - left;
		COLOR.BLACK.bind();
		font.renderCropped(r, caption, left + 1, top + 1, width - 1);
		color.bind();
		font.renderCropped(r, caption, left, top, width);
		COLOR.unbind();
	}

	/** Player {@code n}'s colour: their banner's foreground once they have a faction, the lobby's before. */
	private COLOR fill(int n) {
		int slot = slotOf[n];
		Faction f = slot < 0 ? null : FACTIONS.getByIndex(slot); // lobby slots are faction slots (spec §5)
		return f instanceof Player ? f.banner().colorFG() : colour(colorOf[n]);
	}

	private static void arrow(SPRITE_RENDERER r, COLOR fill, int x, int y) {
		for (int row = 0; row < ARROW.length; row++) {
			String line = ARROW[row];
			for (int col = 0; col < line.length(); col++) {
				char ch = line.charAt(col);
				if (ch == ' ')
					continue;
				COLOR c = ch == 'X' ? COLOR.BLACK : fill;
				int px = x + col * ARROW_SCALE;
				int py = y + row * ARROW_SCALE;
				c.render(r, px, px + ARROW_SCALE, py, py + ARROW_SCALE);
			}
		}
		COLOR.unbind();
	}

	/** The name in bold, its letters {@link #LETTER_GAP} apart: a dark shadow, then each letter twice one pixel apart. */
	private static void name(SPRITE_RENDERER r, String name, COLOR color, int x, int y) {
		COLOR.BLACK.bind();
		letters(r, name, x + 1, y + 1);
		color.bind();
		letters(r, name, x, y);
		COLOR.unbind();
	}

	private static void letters(SPRITE_RENDERER r, String name, int x, int y) {
		Font f = UI.FONT().M;
		for (int i = 0; i < name.length(); i++) {
			char ch = name.charAt(i);
			f.renderChar(r, ch, x, y, 1.0);
			f.renderChar(r, ch, x + 1, y, 1.0);
			x += f.width(ch, 1.0) + 1 + LETTER_GAP;
		}
	}

	/** Every other player's cursor on the world, on a world minimap (SOS-124); {@code map} is its body. */
	public void renderWorldMinimap(SPRITE_RENDERER r, RECTANGLE map) {
		if (setup.changes() != namedChanges)
			names();
		Cursors c = setup.cursors();
		int border = (map.width() - WorldMinimap.WIDTH) / 2;
		for (int i = 0; i < c.count(); i++) {
			if (c.place(i) != Cursors.WORLD)
				continue;
			int x = map.x1() + border + WorldMinimap.WIDTH * c.x(i) / WORLD.PWIDTH();
			int y = map.y1() + border + WorldMinimap.HEIGHT * c.y(i) / WORLD.PHEIGHT();
			cross(r, playerColour(c.playerId(i)), x, y, MINIMAP_ARM);
		}
		if (!setup.playing())
			return;
		List<MapMarker> markers = setup.markers();
		for (int i = 0; i < markers.size(); i++) {
			MapMarker marker = markers.get(i);
			if (marker.world()) {
				int x = worldMinimapX(map, border, marker.x());
				int y = worldMinimapY(map, border, marker.y());
				MpMarkerSymbols.draw(r, marker.symbol(), x, y, 1);
			}
		}
		MapPings pings = setup.mapPings();
		for (int i = 0; i < pings.count(); i++) {
			Ping ping = pings.get(i);
			if (!ping.world())
				continue;
			int x = worldMinimapX(map, border, ping.x());
			int y = worldMinimapY(map, border, ping.y());
			pingMark(r, pingColour(ping.playerId()), x, y, MINIMAP_ARM);
		}
	}

	private static int worldMinimapX(RECTANGLE map, int border, int tile) {
		return map.x1() + border + WorldMinimap.WIDTH * tileCenter(tile) / WORLD.PWIDTH();
	}

	private static int worldMinimapY(RECTANGLE map, int border, int tile) {
		return map.y1() + border + WorldMinimap.HEIGHT * tileCenter(tile) / WORLD.PHEIGHT();
	}

	/**
	 * Every other player's cursor on {@code place}, on the city minimap (SOS-124): one pixel per tile around
	 * {@code window}'s centre, as the game's {@code UIMinimapPanel} draws it; {@code map} is its body.
	 */
	public void renderCityMinimap(SPRITE_RENDERER r, RECTANGLE map, GameWindow window, int place) {
		if (setup.changes() != namedChanges)
			names();
		Cursors c = setup.cursors();
		int left = map.x1() + GFrame.MARGIN - (window.tiles().cX() - map.width() / 2);
		int top = map.y1() + GFrame.MARGIN - (window.tiles().cY() - map.height() / 2);
		for (int i = 0; i < c.count(); i++) {
			if (c.place(i) != place)
				continue;
			int x = left + c.x(i) / C.TILE_SIZE;
			int y = top + c.y(i) / C.TILE_SIZE;
			if (map.holdsPoint(x, y))
				cross(r, playerColour(c.playerId(i)), x, y, MINIMAP_ARM);
		}
		if (!setup.playing())
			return;
		List<MapMarker> markers = setup.markers();
		for (int i = 0; i < markers.size(); i++) {
			MapMarker marker = markers.get(i);
			int x = left + marker.x();
			int y = top + marker.y();
			if (!marker.world() && map.holdsPoint(x, y))
				MpMarkerSymbols.draw(r, marker.symbol(), x, y, 1);
		}
		MapPings pings = setup.mapPings();
		for (int i = 0; i < pings.count(); i++) {
			Ping ping = pings.get(i);
			int x = left + ping.x();
			int y = top + ping.y();
			if (!ping.world() && map.holdsPoint(x, y))
				pingMark(r, pingColour(ping.playerId()), x, y, MINIMAP_ARM);
		}
	}

	private static int tileCenter(int tile) {
		return tile * C.TILE_SIZE + C.TILE_SIZEH;
	}

	private COLOR pingColour(int playerId) {
		int n = nameIndex(playerId);
		// Co-op players share one faction; its banner colour would make all pings look alike.
		return n < 0 ? COLOR.WHITE100 : colour(colorOf[n]);
	}

	private static void pingMark(SPRITE_RENDERER r, COLOR color, int x, int y, int radius) {
		COLOR.BLACK.renderFrame(r, x - radius - 1, x + radius + 2, y - radius - 1, y + radius + 2, 0, 3);
		color.renderFrame(r, x - radius, x + radius + 1, y - radius, y + radius + 1, 0, 1);
		color.render(r, x - 1, x + 2, y - 1, y + 2);
		COLOR.unbind();
	}

	private COLOR playerColour(int playerId) {
		int n = nameIndex(playerId);
		return n < 0 ? COLOR.WHITE100 : fill(n);
	}

	private static void cross(SPRITE_RENDERER r, COLOR color, int x, int y, int arm) {
		color.render(r, x - arm, x + arm + 1, y - 1, y + 2);
		color.render(r, x - 1, x + 2, y - arm, y + arm + 1);
		COLOR.unbind();
	}

	private void names() {
		namedChanges = setup.changes();
		List<LobbyPlayer> players = setup.players();
		named = Math.min(players.size(), names.length);
		for (int i = 0; i < named; i++) {
			LobbyPlayer p = players.get(i);
			nameIds[i] = p.id();
			colorOf[i] = i;
			slotOf[i] = setup.factions() == null ? -1 : setup.factions().slotOf(p.id());
			names[i] = p.name();
		}
	}

	private int nameIndex(int playerId) {
		for (int i = 0; i < named; i++)
			if (nameIds[i] == playerId)
				return i;
		return -1;
	}
}
