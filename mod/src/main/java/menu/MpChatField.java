package menu;

import java.util.function.Consumer;

import init.sprite.UI.UI;
import snake2d.Input.CHAR_LISTENER;
import snake2d.Mouse;
import snake2d.SPRITE_RENDERER;
import snake2d.util.color.COLOR;
import snake2d.util.gui.clickable.CLICKABLE;
import snake2d.util.sprite.text.Font;
import snake2d.util.sprite.text.Str;
import polis.game.CoopChrome;
import polis.session.Chat;
import util.colors.GCOLOR;

/**
 * Polis: the chat's one-line field (spec §12), for the lobby and the running game: the game's own fields read the
 * mouse through the in-game VIEW and don't scroll, and a message is longer than the box. It shows the end of the text,
 * with the caret after it. A click focuses it; Enter submits the text and leaves it.
 */
final class MpChatField extends CLICKABLE.ClickableAbs {

	private final Font font = UI.FONT().M;
	private final CharSequence prompt;
	private final CHAR_LISTENER input;

	MpChatField(int width, Consumer<String> say) {
		this(width, Chat.MAX_TEXT, "Click to chat", say);
	}

	MpChatField(int width, int limit, CharSequence prompt, Consumer<String> submit) {
		this.prompt = prompt;
		this.input = new CHAR_LISTENER(limit) {
			@Override
			protected void acceptChar(char c) {
				if (!Character.isISOControl(c) && !Character.isSurrogate(c) && c != 0xFFFF)
					super.acceptChar(c);
			}

			@Override
			protected void enter() {
				unfocus();
				String text = text().toString();
				del();
				submit.accept(text);
			}

			@Override
			protected void change() {
			}
		};
		body.setWidth(width);
		body.setHeight(height());
	}

	static int height() {
		return UI.FONT().M.height() + 12;
	}

	String text() {
		return input.text().toString();
	}

	void set(CharSequence text) {
		input.set(text);
	}

	void unfocus() {
		if (Mouse.currentClicked == this)
			Mouse.currentClicked = null;
	}

	@Override
	protected void render(SPRITE_RENDERER r, float ds, boolean isActive, boolean isSelected, boolean isHovered) {
		boolean focused = Mouse.currentClicked == this;
		GCOLOR.UI().bg(isActive, isSelected, isHovered).render(r, body);
		// The keyboard forgets its listener every frame; the focused field claims it again.
		if (focused)
			input.listen();
		if (isHovered || focused)
			GCOLOR.UI().NORMAL.hovered.render(r, body);
		int x = body.x1() + 6;
		int y = body.y1() + (body.height() - font.height()) / 2;
		Str text = input.text();
		if (text.length() == 0 && !focused) {
			COLOR.WHITE65.bind();
			font.render(r, prompt, x, y);
			COLOR.unbind();
		} else {
			int start = lastThatFits(text, body.width() - 24);
			font.render(r, text, x, y, start, text.length(), 1.0);
			if (focused)
				font.render(r, "|", x + font.width(text, start, text.length(), 1.0) + 2, y);
		}
		(focused || isHovered ? CoopChrome.GOLD : CoopChrome.RULE).renderFrame(r, body, 0, 2);
	}

	/** Where the text's end that fits in {@code width} starts. */
	private int lastThatFits(Str text, int width) {
		int start = text.length();
		int used = 0;
		while (start > 0) {
			used += font.width(text.charAt(start - 1), 1.0);
			if (used > width)
				break;
			start--;
		}
		return start;
	}

	@Override
	public boolean click() {
		if (!super.click())
			return false;
		Mouse.currentClicked = this;
		return true;
	}
}
