package polis.campaign;

/** The short, single-line note kept with a campaign save. */
public final class HandoffNote {

    public static final int MAX_TEXT = 200;

    private HandoffNote() {
    }

    /** One line of plain text safe for the game's font and the campaign record's key/value format. */
    public static String clean(String text) {
        StringBuilder note = new StringBuilder(Math.min(text.length(), MAX_TEXT));
        for (int i = 0; i < text.length() && note.length() < MAX_TEXT; i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                if (note.length() > 0 && note.charAt(note.length() - 1) != ' ')
                    note.append(' ');
            } else if (!Character.isISOControl(c) && !Character.isSurrogate(c) && c != 0xFFFF) {
                note.append(c);
            }
        }
        return note.toString().stripTrailing();
    }
}
