package it.polimi.ingsw.view.tui.screens;

import it.polimi.ingsw.client.ClientBoot;
import it.polimi.ingsw.client.Online;
import it.polimi.ingsw.view.tui.Clipboard;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.LocalAddress;
import it.polimi.ingsw.view.tui.Frame;
import it.polimi.ingsw.view.tui.frame.Block;
import it.polimi.ingsw.view.tui.screens.Panels;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.input.ScreenChanged;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The first screen: the name of the game, and where to play it. And the one to come back to when
 * the connection is lost.
 *
 * @author Daniele Toniolo
 */
public class Connect implements TuiScreenView {
    private String question = I18n.get("connect.heading");
    private String message;
    private String code;
    private TuiScreenView next = this;

    /**
     * Asks until the player is somewhere, or wants to leave. A wrong address, or a friend who cannot
     * be reached, is worth another go.
     */
    @Override
    public void readCommand(Parser parser) {
        while (next == this) {
            question = I18n.get("connect.heading");
            int choice = parser.getCommand(List.of(I18n.get("tui.joinTcp"), I18n.get("tui.joinRmi"),
                    I18n.get("host.button"), I18n.get("online.button"), I18n.get("tui.closeProgram")));
            question = "";
            boolean in = switch (choice) {
                case 0 -> join(parser, ClientBoot.Transport.TCP);
                case 1 -> join(parser, ClientBoot.Transport.RMI);
                case 2 -> host(parser);
                case 3 -> joinFriend(parser);
                default -> false;
            };
            if (in) {
                next = new LogIn();
            } else if (choice == 4) {
                next = ClosingProgram.leaving(this);
                return;
            }
        }
    }

    private boolean join(Parser parser, ClientBoot.Transport transport) {
        message = null;
        String address = parser.readText(I18n.get("connect.addressPrompt") + ":", ClientBoot.lastAddress(),
                typed -> !typed.isBlank(), I18n.get("connect.noAddress"));
        say(I18n.get("connect.connecting"));
        message = ClientBoot.dial(transport, address);
        if (message == null) {
            ClientBoot.remember(address, transport);
        }
        return message == null;
    }

    private boolean host(Parser parser) {
        message = I18n.get("host.addressExplain");
        String address = parser.readText(I18n.get("host.address") + ":", LocalAddress.best(),
                typed -> !typed.isBlank(), I18n.get("connect.noAddress"));
        say(I18n.get("connect.connecting"));
        message = ClientBoot.host(address);
        if (message == null) {
            message = ClientBoot.dialHome();
        }
        return message == null;
    }

    /**
     * Comes in with an invitation from somebody on another network.
     *
     * @return whether the player is in. If not, the screen says why
     */
    private boolean joinFriend(Parser parser) {
        message = I18n.get("online.pasteInvite");
        String invitation = parser.readText(I18n.get("tui.invitation") + ":", "", _ -> true, "");
        say(I18n.get("online.making"));

        Online.Answer answer;
        try {
            answer = Online.answer(invitation);
        } catch (Online.Refusal e) {
            message = e.getMessage();
            return false;
        }

        // Whichever comes first: the host, who ends the question from outside, or a player who
        // has had enough.
        AtomicReference<String> outcome = new AtomicReference<>();
        Thread.ofVirtual().name("tui-enter").start(() -> {
            try {
                answer.enter();
                outcome.set("");
            } catch (Online.Refusal e) {
                outcome.set(e.getMessage());
            }
            parser.changeScreen();
        });

        code = answer.code();
        boolean copied = Clipboard.copy(code);
        message = I18n.get(!answer.isEnough() ? "online.homeOnly" : copied ? "tui.codeCopied" : "tui.codeNotCopied");
        question = I18n.get("online.waiting");
        boolean leaving = false;
        while (true) {
            try {
                int choice = parser.getCommand(leaving ? List.of()
                        : List.of(I18n.get("tui.copyAgain"), I18n.get("common.cancel")));
                if (!leaving && choice == 1) {
                    // Not back yet: the wait ends by changing the screen, and that is not to be
                    // taken for the next question's.
                    leaving = true;
                    question = "";
                    answer.giveUp();
                } else if (!leaving) {
                    message = I18n.get(Clipboard.copy(code) ? "tui.codeCopied" : "tui.codeNotCopied");
                }
            } catch (ScreenChanged _) {
                if (outcome.get() == null) {
                    continue;
                }
                boolean in = !leaving && outcome.get().isEmpty();
                code = null;
                message = in || leaving ? null : outcome.get();
                return in;
            }
        }
    }

    /** Something to read while nothing is being asked. */
    private void say(String words) {
        message = words;
        Frame.requestRedraw();
    }

    @Override
    public TuiScreenView setNewScreen() {
        TuiScreenView chosen = next;
        next = this;
        return chosen;
    }

    @Override
    public Block body(int width, int height) {
        return code == null ? Panels.banner(width) : Panels.code(I18n.get("online.sendReply"), code, width);
    }

    @Override
    public String lineBeforeInput() {
        return question;
    }

    @Override
    public String message() {
        return message;
    }

    @Override
    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public TuiScreens getType() {
        return TuiScreens.Connect;
    }

    @Override
    public void setNextScreen(TuiScreenView nextScreen) {
    }
}
