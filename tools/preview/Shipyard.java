import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.polimi.ingsw.view.miniModel.components.BatteryView;
import it.polimi.ingsw.view.miniModel.components.CabinView;
import it.polimi.ingsw.view.miniModel.components.CannonView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.ConnectorsView;
import it.polimi.ingsw.view.miniModel.components.EngineView;
import it.polimi.ingsw.view.miniModel.components.LifeSupportBrownView;
import it.polimi.ingsw.view.miniModel.components.LifeSupportPurpleView;
import it.polimi.ingsw.view.miniModel.components.ShieldView;
import it.polimi.ingsw.view.miniModel.components.StorageView;
import it.polimi.ingsw.view.miniModel.good.GoodView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Builds ships that could have been built: real tiles, pipes that meet pipes, engines at the back
 * with nothing behind them and cannons at the front with nothing ahead.
 *
 * The preview used to scatter pictures over a hull. That was enough to see that a screen loaded and
 * useless for judging how a ship looks, which is most of what the game shows.
 */
final class Shipyard {
    private static final String[] HULL = {"..x.x..", ".xxxxx.", "xxxxxxx", "xxxxxxx", "xxx.xxx"};
    /** North, west, south, east: the order the tile file lists its sides in. */
    private static final int[][] SIDES = {{-1, 0}, {0, -1}, {1, 0}, {0, 1}};

    private final JsonNode tiles;
    private final List<Integer> left = new ArrayList<>();

    Shipyard() {
        try (var in = Shipyard.class.getResourceAsStream("/json/Tiles.json")) {
            tiles = new ObjectMapper().readTree(in);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        for (int i = 0; i < 152; i++) left.add(i);
        Collections.shuffle(left, new Random(5));
    }

    /** Any tile still in the box, face up. */
    ComponentView draw() {
        ComponentView tile = view(left.removeFirst(), 0, new Random(1));
        tile.setCovered(false);
        return tile;
    }

    /** A tile, which way round it is, and where it goes. */
    private record Part(int id, int turn, int row, int col) {
    }

    /**
     * Fills a second-level hull outwards from the cabin of that id.
     *
     * One try leaves holes, and may leave a ship with no batteries. Whoever plays goes back and
     * does better, and so does this: the fullest and most varied of a good many tries is built.
     */
    void build(SpaceShipView ship, int cabin, long seed) {
        List<Part> best = List.of();
        for (int attempt = 0; attempt < 150; attempt++) {
            List<Part> plan = plan(cabin, new Random(seed * 1000 + attempt));
            if (worth(plan) > worth(best)) best = plan;
        }
        Random random = new Random(seed);
        for (Part part : best) {
            left.remove(Integer.valueOf(part.id));
            ship.placeComponent(view(part.id, part.turn, random),
                    part.row + SpaceShipView.ROW_OFFSET, part.col + SpaceShipView.COL_OFFSET);
        }
    }

    private int worth(List<Part> plan) {
        return plan.size() + 4 * (int) plan.stream().map(part -> tiles.get(part.id).get("type").asText())
                .filter(kind -> List.of("Battery", "Storage", "Shield", "Cabin", "Engine", "Cannon").contains(kind)).distinct().count();
    }

    private List<Part> plan(int cabin, Random random) {
        List<Integer> box = new ArrayList<>(left);
        Collections.shuffle(box, random);
        List<Part> plan = new ArrayList<>();
        String[][][] placed = new String[5][7][];
        placed[2][3] = sides(cabin, 0);
        plan.add(new Part(cabin, 0, 2, 3));

        for (int pass = 0; pass < 3; pass++) {
            List<int[]> cells = new ArrayList<>();
            for (int r = 0; r < 5; r++) for (int c = 0; c < 7; c++) if (HULL[r].charAt(c) == 'x') cells.add(new int[]{r, c});
            Collections.shuffle(cells, random);
            cells.sort((a, b) -> Integer.compare(Math.abs(a[0] - 2) + Math.abs(a[1] - 3), Math.abs(b[0] - 2) + Math.abs(b[1] - 3)));
            for (int[] cell : cells) {
                if (placed[cell[0]][cell[1]] == null) fill(box, plan, placed, cell[0], cell[1], random);
            }
        }
        return plan;
    }

    private void fill(List<Integer> box, List<Part> plan, String[][][] placed, int r, int c, Random random) {
        boolean back = !inside(r + 1, c), front = !inside(r - 1, c);
        for (int id : List.copyOf(box)) {
            String kind = tiles.get(id).get("type").asText();
            boolean engine = kind.equals("Engine"), cannon = kind.equals("Cannon");
            // An engine wants nothing behind it, and a cannon nothing ahead.
            if (engine && !back || cannon && !front) continue;
            if (!engine && back && c != 3 && random.nextInt(10) > 0 || !cannon && front && !back && random.nextInt(10) > 0) continue;
            if (plan.stream().filter(part -> tiles.get(part.id).get("type").asText().equals(kind)).count() > 5) continue;
            for (int turn = 0; turn < (engine || cannon ? 1 : 4); turn++) {
                if (fits(placed, sides(id, turn), r, c)) {
                    box.remove(Integer.valueOf(id));
                    placed[r][c] = sides(id, turn);
                    plan.add(new Part(id, turn, r, c));
                    return;
                }
            }
        }
    }

    private static boolean inside(int r, int c) {
        return r >= 0 && r < 5 && c >= 0 && c < 7 && HULL[r].charAt(c) == 'x';
    }

    private String[] sides(int id, int turn) {
        String[] sides = new String[4];
        for (int i = 0; i < 4; i++) sides[i] = tiles.get(id).get("connectors").get((i + turn) % 4).asText();
        return sides;
    }

    private static boolean fits(String[][][] placed, String[] sides, int r, int c) {
        boolean joined = false;
        for (int i = 0; i < 4; i++) {
            int nr = r + SIDES[i][0], nc = c + SIDES[i][1];
            if (!inside(nr, nc) || placed[nr][nc] == null) continue;
            String mine = sides[i], theirs = placed[nr][nc][(i + 2) % 4];
            boolean mineShut = mine.equals("EMPTY"), theirsShut = theirs.equals("EMPTY");
            if (mineShut != theirsShut) return false;
            if (mineShut) continue;
            if (!mine.equals(theirs) && !mine.equals("TRIPLE") && !theirs.equals("TRIPLE")) return false;
            joined = true;
        }
        return joined;
    }

    /** The tile as the client would hold it, with something on board. */
    private ComponentView view(int id, int turn, Random random) {
        JsonNode tile = tiles.get(id);
        int[] open = {1, 1, 1, 1};
        return switch (tile.get("type").asText()) {
            case "Battery" -> {
                int size = tile.get("energyNumber").asInt();
                BatteryView battery = new BatteryView(id, open, turn, size);
                battery.setNumberOfBatteries(Math.max(1, size - random.nextInt(2)));
                yield battery;
            }
            case "Storage" -> {
                int size = tile.get("goodsCapacity").asInt();
                boolean red = tile.get("dangerous").asBoolean();
                StorageView storage = new StorageView(id, open, turn, red, size);
                GoodView[] goods = {GoodView.YELLOW, GoodView.GREEN, GoodView.BLUE};
                for (int i = 0; i < size - random.nextInt(2); i++) storage.addGood(red ? GoodView.RED : goods[random.nextInt(3)]);
                yield storage;
            }
            case "Cabin" -> {
                CabinView cabin = new CabinView(id, open, turn);
                cabin.setCrewNumber(2);
                yield cabin;
            }
            case "Engine" -> new EngineView(id, open, turn, tile.get("engineStrength").asInt());
            case "Cannon" -> new CannonView(id, open, turn, tile.get("cannonStrength").asInt());
            case "Shield" -> new ShieldView(id, open, turn, new boolean[]{true, false, false, true});
            case "LifeSupportBrown" -> new LifeSupportBrownView(id, open, turn);
            case "LifeSupportPurple" -> new LifeSupportPurpleView(id, open, turn);
            default -> new ConnectorsView(id, open, turn);
        };
    }
}
