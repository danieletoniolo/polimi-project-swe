package it.polimi.ingsw.client;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.lobby.clientToServer.JoinLobby;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.network.p2p.BadCodeException;
import it.polimi.ingsw.network.p2p.Invitations;
import it.polimi.ingsw.network.p2p.P2PConnection;
import it.polimi.ingsw.network.p2p.PeerLink;
import it.polimi.ingsw.network.exceptions.ConnectionException;
import it.polimi.ingsw.server.GameServer;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.lobby.LobbyView;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Playing with somebody on another network, with nothing in between: whoever hosts sends a code,
 * the friend sends one back, and the two machines find each other.
 * <p>
 * Both interfaces go through here, as they do through {@link ClientBoot} for a server with an
 * address. Everything blocks, some of it for minutes: never on a thread that draws.
 *
 * @author Daniele Toniolo
 */
public final class Online {
    /** Two machines that can reach each other do it in a second or two, even on a bad line. */
    private static final Duration LOOKING = Duration.ofSeconds(30);

    /** As long as an invitation is good for: the other one has a chat to open and a code to paste. */
    private static final Duration WAITING = Duration.ofMinutes(30);

    private static final Duration HANDSHAKE = Duration.ofSeconds(10);

    /** Kept for as long as the program: an answer can come long after the invitation was put away. */
    private static final Invitations INVITATIONS = new Invitations();

    private Online() {
    }

    /** Why something did not work, in words ready to show. */
    public static final class Refusal extends Exception {
        /** Exceptions are serializable, whether or not anybody sends this one. */
        private static final long serialVersionUID = 1L;

        private final boolean spent;

        private Refusal(String reason, boolean spent) {
            super(reason);
            this.spent = spent;
        }

        private Refusal(String reason) {
            this(reason, false);
        }

        /** Whether the invitation went with it, and it takes another one. */
        public boolean spent() {
            return spent;
        }
    }

    /**
     * A code for one more friend. Only while this program is hosting.
     *
     * @throws Refusal if this machine cannot make one
     */
    public static String invite() throws Refusal {
        try {
            return INVITATIONS.next();
        } catch (RuntimeException | LinkageError e) {
            throw noCode(e);
        }
    }

    /**
     * Lets in the friend who sent this answer, once the two machines have found each other. They go
     * straight to the game this player is waiting in.
     *
     * @throws Refusal if the code is no use, or if they cannot reach each other: then the invitation
     *                 is {@link Refusal#spent}
     */
    public static void admit(String reply) throws Refusal {
        try {
            P2PConnection friend = INVITATIONS.accept(reply, LOOKING);
            LobbyView here = MiniModel.getInstance().getCurrentLobby();
            GameServer.running().orElseThrow().admit(friend, here == null ? null : here.getLobbyName());
        } catch (BadCodeException e) {
            throw new Refusal(why(e.reason(), Invitations.REPLY_MARK));
        } catch (ConnectionException e) {
            throw new Refusal(I18n.get("online.unreachable"), true);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Refusal(I18n.get("online.unreachable"), true);
        }
    }

    /**
     * Takes up an invitation.
     *
     * @return the answer to send back
     * @throws Refusal if the code is no use, or this machine cannot make one
     */
    public static Answer answer(String invitation) throws Refusal {
        try {
            return new Answer(PeerLink.join(invitation));
        } catch (BadCodeException e) {
            throw new Refusal(why(e.reason(), Invitations.INVITE_MARK));
        } catch (RuntimeException | LinkageError e) {
            throw noCode(e);
        }
    }

    /** What a guest sends back, and the way in once the host has it. */
    public static final class Answer {
        private final PeerLink link;

        private Answer(PeerLink link) {
            this.link = link;
        }

        /** The code to send to whoever sent the invitation. */
        public String code() {
            return link.code();
        }

        /**
         * Whether the code can do its job: it leads here from another network, or there is no need
         * for it to, because the host is on this one and has been found.
         */
        public boolean isEnough() {
            return reachesInternet(link.code()) || link.found();
        }

        /**
         * Waits for the host to paste the code, and then for its server to answer.
         *
         * @throws Refusal if it never happens, or after {@link #giveUp}
         */
        public void enter() throws Refusal {
            try {
                Client.transceiver.connect(UUID.randomUUID(), link.await(WAITING));
            } catch (ConnectionException e) {
                throw new Refusal(I18n.get("online.nobodyCame"));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new Refusal(I18n.get("online.nobodyCame"));
            }
            if (!ClientBoot.awaitUserId(HANDSHAKE)) {
                ClientBoot.startOver();
                throw new Refusal(I18n.get("connect.noHandshake"));
            }
        }

        /** Stops waiting. The code is no good any more. */
        public void giveUp() {
            link.close();
        }
    }

    /**
     * Goes and sits in the game the invitation was for. Once, and once the player has a name.
     *
     * @return what the server said, or nothing if this player was not invited to any game
     */
    public static Optional<StatusEvent> takeSeat() {
        MiniModel model = MiniModel.getInstance();
        String lobby = model.getInvitedTo();
        if (lobby == null) {
            return Optional.empty();
        }
        StatusEvent answer = JoinLobby.requester(Client.transceiver, new Object())
                .request(new JoinLobby(model.getUserID(), lobby));
        model.setInvitedTo(null);
        return Optional.of(answer);
    }

    /** Whether that text is an invitation, or most of one: worth putting where it goes. */
    public static boolean isInvitation(String text) {
        return text != null && text.strip().startsWith(Invitations.INVITE_MARK);
    }

    /** Whether that text is the answer to one. */
    public static boolean isAnswer(String text) {
        return text != null && text.strip().startsWith(Invitations.REPLY_MARK);
    }

    /**
     * Whether a code made here is any use to somebody on another network. It is not when this one
     * lets nothing through, and it is better to know before sending it than after half a minute.
     */
    public static boolean reachesInternet(String code) {
        return Invitations.reachesInternet(code);
    }

    private static Refusal noCode(Throwable e) {
        Logger.getInstance().logError("No code could be made: " + e, true);
        return new Refusal(I18n.get("online.noCode"));
    }

    /** @param mark how the code that belongs there starts */
    private static String why(BadCodeException.Reason reason, String mark) {
        return switch (reason) {
            case EMPTY -> I18n.get("online.code.empty");
            case NOT_A_CODE -> I18n.get("online.code.notACode", mark);
            case DAMAGED -> I18n.get("online.code.damaged");
            case WRONG_KIND -> I18n.get("online.code.wrongKind", mark);
            case OTHER_VERSION -> I18n.get("online.code.otherVersion");
            case EXPIRED -> I18n.get("online.code.expired");
            case UNKNOWN_INVITE -> I18n.get("online.code.unknownInvite");
        };
    }
}
