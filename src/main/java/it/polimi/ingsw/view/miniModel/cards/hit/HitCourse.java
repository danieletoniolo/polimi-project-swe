package it.polimi.ingsw.view.miniModel.cards.hit;

import it.polimi.ingsw.view.miniModel.board.LevelView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;

/**
 * Where a hit goes, once the dice have said along which line.
 * <p>
 * The server decides what becomes of a hit, and sends no more than that. Which part of the ship is in
 * the way, and which cannon takes care of it without being asked, can be told from the ship: they
 * change nothing, but they are what there is to see.
 *
 * @param hit    what is coming, and from which side
 * @param line   the row or the column it comes along, as the server numbers them
 * @param target the first part of the ship in its way, or null if there is none
 * @param gun    the cannon that shoots it down by itself, or null
 * @author Daniele Toniolo
 */
public record HitCourse(HitView hit, int line, ComponentView target, ComponentView gun) {

    /**
     * Follows a hit to the ship.
     *
     * @param ship what it is coming at
     * @param line the sum of the dice, less one
     */
    public static HitCourse of(SpaceShipView ship, HitView hit, int line) {
        HitDirectionView side = hit.getDirection();
        // Both are looked for all the way across, whichever way the grid is longer.
        int across = Math.max(ship.getSpaceShip().length, ship.getSpaceShip()[0].length);
        ComponentView target = null;
        for (int far = 0; far < across && target == null; far++) {
            target = part(ship, side, line, far);
        }
        ComponentView gun = null;
        if (hit.getType() == HitTypeView.LARGEMETEOR && target != null) {
            // From ahead only the cannons of that column can reach it. From anywhere else, those on either side too.
            int aside = side == HitDirectionView.NORTH || ship.getLevel() != LevelView.SECOND ? 0 : 1;
            for (int by = -aside; by <= aside; by++) {
                for (int far = 0; far < across; far++) {
                    ComponentView part = part(ship, side, line + by, far);
                    // The one in line with it, when there is a choice.
                    if (part != null && part.getType() == ComponentTypeView.SINGLE_CANNON && facing(part) == side && (gun == null || by == 0)) {
                        gun = part;
                    }
                }
            }
        }
        return new HitCourse(hit, line, target, gun);
    }

    /** Which side of the ship a part looks to. It is turned clockwise, and the sides go the other way round. */
    private static HitDirectionView facing(ComponentView part) {
        return HitDirectionView.fromValue(Math.floorMod(-part.getClockWise(), 4));
    }

    /** The part so many places in from that side, along that line, or null if there is nothing there. */
    private static ComponentView part(SpaceShipView ship, HitDirectionView side, int line, int far) {
        ComponentView[][] parts = ship.getSpaceShip();
        int row = switch (side) {
            case NORTH -> far;
            case SOUTH -> parts.length - 1 - far;
            case EAST, WEST -> line - SpaceShipView.ROW_OFFSET;
        };
        int col = switch (side) {
            case WEST -> far;
            case EAST -> parts[0].length - 1 - far;
            case NORTH, SOUTH -> line - SpaceShipView.COL_OFFSET;
        };
        if (row < 0 || row >= parts.length || col < 0 || col >= parts[row].length) {
            return null;
        }
        ComponentView part = parts[row][col];
        return part == null || part.getType() == ComponentTypeView.GENERIC ? null : part;
    }
}
