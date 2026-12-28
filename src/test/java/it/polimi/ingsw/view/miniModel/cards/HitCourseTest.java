package it.polimi.ingsw.view.miniModel.cards;

import it.polimi.ingsw.model.cards.hits.Direction;
import it.polimi.ingsw.model.cards.hits.Hit;
import it.polimi.ingsw.model.cards.hits.HitType;
import it.polimi.ingsw.model.game.board.Level;
import it.polimi.ingsw.model.player.PlayerColor;
import it.polimi.ingsw.model.spaceship.Cannon;
import it.polimi.ingsw.model.spaceship.Component;
import it.polimi.ingsw.model.spaceship.ConnectorType;
import it.polimi.ingsw.model.spaceship.Connectors;
import it.polimi.ingsw.model.spaceship.Shield;
import it.polimi.ingsw.model.spaceship.SpaceShip;
import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitCourse;
import it.polimi.ingsw.view.miniModel.cards.hit.HitDirectionView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitView;
import it.polimi.ingsw.view.miniModel.components.CannonView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.ConnectorsView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import java.util.Random;
import org.javatuples.Pair;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is shown of a hit has to be what the server means by its answer, on whatever ship. */
class HitCourseTest {
    private static final int SHIPS = 150;

    @ParameterizedTest
    @EnumSource(Level.class)
    void itGoesWhereTheServerSays(Level level) {
        Random random = new Random(7);
        int[] seen = new int[5];
        for (int i = 0; i < SHIPS; i++) {
            SpaceShip ship = build(level, random);
            SpaceShipView view = seenFrom(ship, level);
            for (HitType type : HitType.values()) {
                for (Direction side : Direction.values()) {
                    for (int line = 1; line <= 11; line++) {
                        Pair<Component, Integer> answer = ship.canProtect(line, new Hit(type, side));
                        HitCourse course = HitCourse.of(view, new HitView(HitTypeView.fromValue(type.getValue()), HitDirectionView.fromValue(side.getValue())), line);
                        check(type, answer, course, seen, "ship " + i + ", " + type + " from " + side + " along " + line);
                    }
                }
            }
        }
        for (int times : seen) {
            assertTrue(times > 0, "one of the endings never came up");
        }
    }

    private static void check(HitType type, Pair<Component, Integer> answer, HitCourse course, int[] seen, String where) {
        if (answer.getValue1() == 1) {
            if (course.target() == null) {
                seen[0]++;
            } else if (type == HitType.SMALLMETEOR) {
                seen[1]++;
            } else {
                assertEquals(HitType.LARGEMETEOR, type, where);
                assertNotNull(course.gun(), where + ": something shot it down");
                assertEquals(ComponentTypeView.SINGLE_CANNON, course.gun().getType(), where);
                seen[2]++;
            }
            return;
        }
        assertNotNull(course.target(), where);
        if (type == HitType.LARGEMETEOR && answer.getValue1() == 0) {
            // The server names the cannon that can fire, not what is going to be hit.
            seen[3]++;
            return;
        }
        assertEquals(answer.getValue0().getID(), course.target().getID(), where);
        assertNull(course.gun(), where);
        seen[4]++;
    }

    private static SpaceShip build(Level level, Random random) {
        SpaceShip ship = new SpaceShip(level, PlayerColor.RED);
        for (int id = 1; id <= 60; id++) {
            ConnectorType[] sides = new ConnectorType[4];
            for (int side = 0; side < 4; side++) {
                sides[side] = random.nextInt(3) == 0 ? ConnectorType.EMPTY : ConnectorType.TRIPLE;
            }
            Component part = switch (random.nextInt(12)) {
                case 0 -> new Cannon(id, sides, 1);
                case 1 -> new Cannon(id, sides, 2);
                case 2 -> new Shield(id, sides);
                default -> new Connectors(id, sides);
            };
            for (int turns = random.nextInt(4); turns > 0; turns--) {
                part.rotateClockwise();
            }
            try {
                ship.placeComponent(part, 4 + random.nextInt(5), 3 + random.nextInt(7));
            } catch (IllegalStateException e) {
                // No room there, or nothing to hold on to: one part less.
            }
        }
        return ship;
    }

    private static SpaceShipView seenFrom(SpaceShip ship, Level level) {
        SpaceShipView view = new SpaceShipView(level == Level.SECOND ? LevelView.SECOND : LevelView.LEARNING);
        for (int row = 0; row < 12; row++) {
            for (int col = 0; col < 12; col++) {
                Component part = ship.getComponent(row, col);
                if (part != null) {
                    int[] sides = {0, 0, 0, 0};
                    ComponentView shown = part instanceof Cannon cannon
                            ? new CannonView(part.getID(), sides, part.getClockwiseRotation(), cannon.getCannonStrength())
                            : new ConnectorsView(part.getID(), sides, part.getClockwiseRotation());
                    view.placeComponent(shown, row, col);
                }
            }
        }
        return view;
    }
}
