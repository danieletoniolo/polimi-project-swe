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

import java.util.ArrayList;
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
    private String announced = LocalAddress.best();
    private TuiScreenView next = this;

    /**
     * Asks until the player is somewhere, or wants to leave. A wrong address, or a friend who cannot
     * be reached, is worth another go.
     */
    @Override
    public void readCommand(Parser parser) {
        while (next == this) {
            question = I18n.get("connect.heading");
            int choice = parser.getCommand(List.of(I18n.get("connect.create"), I18n.get("online.button"),
                    I18n.get("connect.advanced"), I18n.get("tui.closeProgram")));
            question = "";
            switch (choice) {
                case 0 -> host();
                case 1 -> joinFriend(parser);
                case 2 -> advanced(parser);
                case 3 -> next = ClosingProgram.leaving(this);
                default -> {
                }
            }
        }
    }

    /** What a game with friends does not need: an address to type, the way there, one to give out. */
    private void advanced(Parser parser) {
        while (next == this) {
            question = I18n.get("connect.advanced");
            List<String> options = new ArrayList<>(List.of(I18n.get("tui.joinTcp"), I18n.get("tui.joinRmi")));
            // Once it has been given out it stays.
            if (ClientBoot.hostedAt().isEmpty()) {
                options.add(I18n.get("tui.announced", announced));
            }
            options.add(I18n.get("common.back"));
            int choice = parser.getCommand(options);
            question = "";
            if (choice == options.size() - 1) {
                message = null;
                return;
            }
            switch (choice) {
                case 0 -> join(parser, ClientBoot.Transport.TCP);
                case 1 -> join(parser, ClientBoot.Transport.RMI);
                case 2 -> {
                    message = I18n.get("host.addressExplain");
                    announced = parser.readText(I18n.get("host.address") + ":", announced,
                            typed -> !typed.isBlank(), I18n.get("connect.noAddress"));
                    message = null;
                }
                default -> {
                }
            }
        }
    }

    /** @param failure why not, or nothing if the player is in */
    private void arrived(String failure) {
        message = failure;
        if (failure == null) {
            next = new LogIn();
        }
    }

    private void host() {
        say(I18n.get("connect.connecting"));
        arrived(ClientBoot.host(announced));
    }

    private void join(Parser parser, ClientBoot.Transport transport) {
        message = null;
        String address = parser.readText(I18n.get("connect.addressPrompt") + ":", ClientBoot.lastAddress(),
                typed -> !typed.isBlank(), I18n.get("connect.noAddress"));
        say(I18n.get("connect.connecting"));
        String failure = ClientBoot.dial(transport, address);
        if (failure == null) {
            ClientBoot.remember(address, transport);
        }
        arrived(failure);
    }

    /** Comes in with an invitation from somebody on another network. If it does not work, the screen says why. */
    private void joinFriend(Parser parser) {
        message = I18n.get("online.pasteInvite");
        String invitation = parser.readText(I18n.get("tui.invitation") + ":", "", _ -> true, "");
        say(I18n.get("online.making"));

        Online.Answer answer;
        try {
            answer = Online.answer(invitation);
        } catch (Online.Refusal e) {
            message = e.getMessage();
            return;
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
                code = null;
                message = null;
                if (!leaving) {
                    arrived(outcome.get().isEmpty() ? null : outcome.get());
                }
                return;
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
        if (code != null) {
            return Panels.code(I18n.get("online.sendReply"), code, width);
        }
        Block name = Panels.banner(width);
        Block choices = Block.of(I18n.get("connect.create") + ". " + I18n.get("connect.createExplain"),
                I18n.get("online.button") + ". " + I18n.get("connect.invitedExplain"));
        // What the first two answers mean, while they are the ones on offer and there is room.
        return question.equals(I18n.get("connect.heading")) && choices.width() <= width && name.height() + 1 + choices.height() <= height
                ? Block.column(1, name, choices) : name;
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
