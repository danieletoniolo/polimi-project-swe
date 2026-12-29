import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.countDown.CountDown;
import it.polimi.ingsw.view.tui.Frame;
import it.polimi.ingsw.view.tui.input.Parser;
import it.polimi.ingsw.view.tui.screens.ConnectionLost;
import it.polimi.ingsw.view.tui.screens.Connect;
import it.polimi.ingsw.view.tui.screens.Deck;
import it.polimi.ingsw.view.tui.screens.Lobby;
import it.polimi.ingsw.view.tui.screens.LogIn;
import it.polimi.ingsw.view.tui.screens.Menu;
import it.polimi.ingsw.view.tui.screens.OtherPlayer;
import it.polimi.ingsw.view.tui.screens.TuiScreenView;
import it.polimi.ingsw.view.tui.screens.ChoosePosition;
import it.polimi.ingsw.view.tui.screens.buildingScreens.MainBuilding;
import it.polimi.ingsw.view.tui.screens.buildingScreens.PickFromPile;
import it.polimi.ingsw.view.tui.screens.buildingScreens.PlaceOnShip;
import it.polimi.ingsw.view.tui.screens.crewScreens.MainCrew;
import it.polimi.ingsw.view.tui.screens.gameScreens.NotClientTurnCards;
import it.polimi.ingsw.view.tui.screens.lobbyScreens.Starting;
import it.polimi.ingsw.view.tui.screens.rewardScreens.MainReward;
import it.polimi.ingsw.view.tui.screens.validation.DestroyOnShip;
import it.polimi.ingsw.view.tui.screens.validation.MainValidation;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Photographs every text screen at a few terminal sizes, the way {@code Preview} does the windows.
 * <p>
 * A text screen looks different at every size, and the old ones were only ever seen at whatever
 * size the terminal of whoever was working on them had. Each one here goes through the same frame
 * the game draws, at three sizes, into a PNG.
 *
 * <pre>
 *   ./galaxytrucker.sh tui-preview [DIR] [screen]
 * </pre>
 * {@code -Dlang=en} for the other language, and {@code -Dsize=30} for letters twice as large.
 */
public class TuiPreview {
    /** A big terminal, an ordinary one, and a small one. */
    private static final int[][] SIZES = {{200, 55}, {120, 40}, {80, 24}};

    record Target(String name, Supplier<TuiScreenView> screen, Function<TuiScreenView, Parser.Ask> ask) {
    }

    public static void main(String[] args) throws Exception {
        I18n.setLocale(Locale.of(System.getProperty("lang", "it")));
        Fixtures.populate();
        CountDown countDown = new CountDown();
        countDown.setSecondsRemaining(5);
        MiniModel.getInstance().setCountDown(countDown);

        Path out = Path.of(args.length > 0 ? args[0] : "target/tui-preview");
        Files.createDirectories(out);
        String only = args.length > 1 ? args[1] : null;

        List<Target> targets = List.of(
                new Target("connect", () -> {
                    Connect connect = new Connect();
                    connect.ask(I18n.get("connect.heading"));
                    return connect;
                }, _ -> new Parser.Choice(List.of(I18n.get("tui.joinTcp"), I18n.get("tui.joinRmi"),
                        I18n.get("tui.closeProgram")), 0)),
                new Target("login", LogIn::new,
                        _ -> new Parser.Field(I18n.get("tui.enterNickname"), "Danie", null)),
                new Target("menu", Menu::new, TuiPreview::options),
                new Target("lobby", Lobby::new, TuiPreview::options),
                new Target("starting", Starting::new, TuiPreview::options),
                new Target("building", MainBuilding::new, TuiPreview::options),
                new Target("pickFromPile", PickFromPile::new, _ -> new Parser.Cursor(14, 5)),
                new Target("placeOnShip", PlaceOnShip::new, _ -> new Parser.Cursor(35, 2 * 7 + 3)),
                new Target("deck", () -> new Deck(MiniModel.getInstance().getDeckViews().getValue0()[0], 1), TuiPreview::options),
                new Target("otherPlayer", () -> new OtherPlayer(MiniModel.getInstance().getOtherPlayers().getFirst(),
                        new MainBuilding()), TuiPreview::options),
                new Target("validation", MainValidation::new, TuiPreview::options),
                new Target("destroyOnShip", () -> new DestroyOnShip(new MainValidation()), _ -> new Parser.Cursor(35, 1 * 7 + 2)),
                new Target("crew", MainCrew::new, TuiPreview::options),
                new Target("position", () -> new ChoosePosition(false), TuiPreview::options),
                new Target("flight", NotClientTurnCards::new, TuiPreview::options),
                new Target("reward", MainReward::new, TuiPreview::options),
                new Target("connectionLost", ConnectionLost::new, _ -> new Parser.Nothing()));

        for (Target target : targets) {
            if (only != null && !only.equals(target.name())) {
                continue;
            }
            TuiScreenView screen = target.screen().get();
            screen.setMessage(null);
            Parser.Ask ask = target.ask().apply(screen);
            for (int[] size : SIZES) {
                List<String> frame = Frame.compose(screen, ask, size[0], size[1]);
                TermShot.png(TermShot.fromAnsi(frame, size[0], size[1]),
                        out.resolve(target.name() + "-" + size[0] + "x" + size[1] + ".png"));
            }
            System.out.println("  reso    " + target.name());
        }
    }

    /** The screen's own options, as the parser would show them, with the second one selected. */
    @SuppressWarnings("unchecked")
    private static Parser.Ask options(TuiScreenView screen) {
        for (Class<?> type = screen.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField("options");
                field.setAccessible(true);
                List<String> options = new ArrayList<>((List<String>) field.get(screen));
                return new Parser.Choice(options, Math.min(1, Math.max(0, options.size() - 1)));
            } catch (NoSuchFieldException e) {
                // Further up.
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return new Parser.Nothing();
    }
}
