package it.polimi.ingsw.view.tui.screens.lobbyScreens;

import it.polimi.ingsw.client.Online;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.tui.Clipboard;
import it.polimi.ingsw.view.tui.Frame;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.Panels;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;
import it.polimi.ingsw.view.tui.screens.TuiScreens;

import java.util.List;

/**
 * How whoever hosts brings in a friend from another network: a code to send, and the friend's own
 * to paste.
 * <p>
 * To the rest of the client it is still the lobby, so a player who comes in is announced and the
 * countdown takes over from here as it does from there.
 *
 * @author Daniele Toniolo
 */
public class Invite implements TuiScreenView {
    private final TuiScreenView lobby;
    private String code;
    private String message;
    private int selected;

    /**
     * @param lobby the screen to go back to
     */
    public Invite(TuiScreenView lobby) {
        this.lobby = lobby;
        makeCode();
    }

    private void makeCode() {
        try {
            code = Online.invite();
            boolean copied = Clipboard.copy(code);
            message = !Online.reachesInternet(code) ? I18n.get("online.homeOnly")
                    : copied ? I18n.get("tui.codeCopied") : null;
        } catch (Online.Refusal e) {
            code = null;
            message = e.getMessage();
        }
    }

    @Override
    public void readCommand(Parser parser) {
        selected = parser.getCommand(List.of(I18n.get("tui.pasteReply"), I18n.get("tui.copyAgain"), I18n.get("tui.back")));
        if (selected != 0) {
            return;
        }
        String reply = parser.readText(I18n.get("tui.reply") + ":", "", _ -> true, "");
        setMessage(I18n.get("online.looking"));
        Frame.requestRedraw();
        try {
            Online.admit(reply);
            lobby.setMessage(I18n.get("online.letInDone"));
            selected = 2;
        } catch (Online.Refusal e) {
            if (e.spent()) {
                makeCode();
            }
            setMessage(e.getMessage());
        }
    }

    @Override
    public TuiScreenView setNewScreen() {
        if (selected == 1 && code != null) {
            setMessage(I18n.get(Clipboard.copy(code) ? "tui.codeCopied" : "tui.codeNotCopied"));
        }
        return selected == 2 ? lobby : this;
    }

    @Override
    public Block body(int width, int height) {
        return code == null ? Block.EMPTY : Panels.code(I18n.get("online.sendInvite"), code, width);
    }

    @Override
    public String title() {
        return I18n.get("online.inviteTitle");
    }

    @Override
    public String message() {
        return message;
    }

    @Override
    public synchronized void setMessage(String message) {
        this.message = message;
    }

    @Override
    public TuiScreens getType() {
        return TuiScreens.Lobby;
    }

    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
    }
}
