package menu;

import polis.campaign.MapMarker.Symbol;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.color.ColorImp;

/** Shared marker shapes for the map, minimap, and symbol picker. */
final class MpMarkerSymbols {

	private static final int SIZE = 7;
	private static final COLOR GOLD = new ColorImp(224, 184, 91);
	private static final COLOR GREEN = new ColorImp(153, 192, 93);
	private static final COLOR BLUE = new ColorImp(131, 175, 211);
	private static final COLOR SILVER = new ColorImp(194, 201, 209);
	private static final COLOR COPPER = new ColorImp(219, 159, 109);
	private static final COLOR RED = new ColorImp(235, 114, 93);

	private MpMarkerSymbols() {
	}

	static String name(Symbol symbol) {
		return switch (symbol) {
			case FLAG -> "Flag";
			case FOOD -> "Food";
			case BUILD -> "Build";
			case DEFEND -> "Defend";
			case RESOURCE -> "Resource";
			case ALERT -> "Alert";
		};
	}

	static COLOR color(Symbol symbol) {
		return switch (symbol) {
			case FLAG -> GOLD;
			case FOOD -> GREEN;
			case BUILD -> BLUE;
			case DEFEND -> SILVER;
			case RESOURCE -> COPPER;
			case ALERT -> RED;
		};
	}

	static void draw(SPRITE_RENDERER r, Symbol symbol, int cx, int cy, int scale) {
		String pixels = pixels(symbol);
		int x1 = cx - SIZE * scale / 2;
		int y1 = cy - SIZE * scale / 2;
		int x2 = x1 + SIZE * scale;
		int y2 = y1 + SIZE * scale;
		COLOR color = color(symbol);
		COLOR.BLACK.render(r, x1 - 2, x2 + 2, y1 - 2, y2 + 2);
		color.renderFrame(r, x1 - 2, x2 + 2, y1 - 2, y2 + 2, 0, 1);
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) {
				if (pixels.charAt(y * (SIZE + 1) + x) == '#') {
					int px = x1 + x * scale;
					int py = y1 + y * scale;
					color.render(r, px, px + scale, py, py + scale);
				}
			}
		}
		COLOR.unbind();
	}

	private static String pixels(Symbol symbol) {
		return switch (symbol) {
			case FLAG -> """
					.####..
					.#####.
					.####..
					.#####.
					.#.....
					.#.....
					###....
					""";
			case FOOD -> """
					...#...
					.#.#.#.
					..###..
					.#.#.#.
					..###..
					...#...
					...#...
					""";
			case BUILD -> """
					...#...
					..###..
					.#####.
					#######
					.#####.
					.##.##.
					.##.##.
					""";
			case DEFEND -> """
					#######
					#..#..#
					#..#..#
					#######
					.#####.
					..###..
					...#...
					""";
			case RESOURCE -> """
					..###..
					.#####.
					#######
					#######
					.#####.
					..###..
					...#...
					""";
			case ALERT -> """
					...#...
					..#.#..
					..###..
					.#.#.#.
					.#...#.
					#..#..#
					#######
					""";
		};
	}
}
