package it.polimi.ingsw.view.tui;

import org.jline.terminal.Terminal;
import org.jline.terminal.impl.ExternalTerminal;
import org.jline.utils.InfoCmp;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** A terminal for a test: what comes down the pipe is what is typed, and what is drawn is thrown away. */
public final class PipedTerminal {
    private static final String TYPE = "xterm-256color";

    private PipedTerminal() {
    }

    /**
     * Not with jline's builder, which first looks for a real terminal by running other programs. They get
     * the input of this one, and on Windows they stop there for as long as somebody else is reading it:
     * under Maven it was ten seconds at a time, and half a minute for every terminal.
     *
     * @param keys where the keys come from
     */
    public static Terminal reading(InputStream keys) throws IOException {
        // The description jline carries with it, or it would run a program to ask for the machine's.
        InfoCmp.setLoadedInfoCmp(TYPE, InfoCmp.getDefaultInfoCmp(TYPE));
        return new ExternalTerminal("test", TYPE, keys, new ByteArrayOutputStream(), StandardCharsets.UTF_8);
    }
}
