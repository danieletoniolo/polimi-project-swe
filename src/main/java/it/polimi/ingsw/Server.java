package it.polimi.ingsw;

import it.polimi.ingsw.network.exceptions.ConnectionException;
import it.polimi.ingsw.server.GameServer;
import it.polimi.ingsw.utils.Logger;

import java.rmi.RemoteException;
import java.util.Scanner;

/**
 * A server on its own, for anyone who wants one that outlives a game.
 * <p>
 * The work itself moved to {@link GameServer}, so that a player can also hold a game open from
 * inside their own client. What is left here is the part that only makes sense in a terminal: the
 * banner, the question, and exiting when it cannot start.
 *
 * @author Vittorio Sironi
 */
public class Server {
    /**
     * @param args not used
     */
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("""
                  ___   __   __     __   _  _  _  _    ____  ____  _  _   ___  __ _  ____  ____    ____  ____  ____  _  _  ____  ____\s
                 / __) / _\\ (  )   / _\\ ( \\/ )( \\/ )  (_  _)(  _ \\/ )( \\ / __)(  / )(  __)(  _ \\  / ___)(  __)(  _ \\/ )( \\(  __)(  _ \\
                ( (_ \\/    \\/ (_/\\/    \\ )  (  )  /     )(   )   /) \\/ (( (__  )  (  ) _)  )   /  \\___ \\ ) _)  )   /\\ \\/ / ) _)  )   /
                 \\___/\\_/\\_/\\____/\\_/\\_/(_/\\_)(__/     (__) (__\\_)\\____/ \\___)(__\\_)(____)(__\\_)  (____/(____)(__\\_) \\__/ (____)(__\\_)
                """);
        System.out.print("Enter the server's hostname: ");
        String hostname = scanner.nextLine();

        // Start up Logger
        System.out.println("\nLogs: \n");
        Logger logger = Logger.getInstance(true, true);

        try {
            GameServer.start(hostname);
        } catch (RemoteException | ConnectionException exception) {
            logger.logError(exception.toString(), true);
            System.exit(1);
        }

        // main returns, and the acceptor thread is not a daemon: the server stays up.
    }
}
