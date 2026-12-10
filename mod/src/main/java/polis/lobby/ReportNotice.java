package polis.lobby;

/** A main menu's local report-sharing decision. The checkbox takes effect only when the player answers. */
public final class ReportNotice {

    private final LobbyPrefs prefs;
    private boolean pending;
    private boolean dontAskAgain;

    public ReportNotice(LobbyPrefs prefs) {
        this.prefs = prefs;
        pending = prefs.askAboutReports;
    }

    public boolean pending() {
        return pending;
    }

    public boolean sharing() {
        return !pending && prefs.reports;
    }

    public boolean dontAskAgain() {
        return dontAskAgain;
    }

    public void toggleDontAskAgain() {
        if (pending)
            dontAskAgain = !dontAskAgain;
    }

    public void answer(boolean share) {
        if (!pending)
            return;
        prefs.reports = share;
        prefs.askAboutReports = !dontAskAgain;
        pending = false;
    }
}
