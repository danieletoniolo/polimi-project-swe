package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.controllers.board.Briefing;
import it.polimi.ingsw.view.gui.controllers.misc.PlayerPlate;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.cards.AbandonedShipView;
import it.polimi.ingsw.view.miniModel.cards.AbandonedStationView;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.CombatZoneView;
import it.polimi.ingsw.view.miniModel.cards.MeteorSwarmView;
import it.polimi.ingsw.view.miniModel.cards.OpenSpaceView;
import it.polimi.ingsw.view.miniModel.cards.PiratesView;
import it.polimi.ingsw.view.miniModel.cards.PlanetsView;
import it.polimi.ingsw.view.miniModel.cards.SlaversView;
import it.polimi.ingsw.view.miniModel.cards.SmugglersView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitView;
import it.polimi.ingsw.view.miniModel.player.MarkerView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import org.javatuples.Pair;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * What the middle of the route is about, at each point of a flight: how far the engines go, whether
 * the cannons are enough, what a landing costs, what stops the next hit.
 * <p>
 * It follows the card and the question being asked, and what has been switched on so far: picking an
 * engine moves the mark of where the ship ends up.
 */
final class FlightBriefing {
    private final MiniModel mm = MiniModel.getInstance();
    private final ShipSystems systems;

    FlightBriefing(ShipSystems systems) {
        this.systems = systems;
    }

    Briefing at(ActionState state, CardView card) {
        MarkerView me = mm.getClientPlayer().getMarkerView();
        return switch (state) {
            case SELECT_GOODS, DISCARD_GOODS -> Briefing.worth();
            // Taking what is offered costs time, whoever offers it.
            case SELECT_ACCEPT, SELECT_PLANET -> Briefing.days(me, days(card));
            case ROLL_DICE, SELECT_SHIELD, PROTECTION_NOT_POSSIBLE, PROTECTION_NOT_REQUIRED -> hits(card);
            case FORCE_GIVE_UP -> arrival();
            default -> about(card, state, me);
        };
    }

    private Briefing about(CardView card, ActionState state, MarkerView me) {
        return switch (card) {
            case OpenSpaceView _ -> Briefing.thrust(state == ActionState.SELECT_ENGINES ? me : null,
                    systems.thrust(), mm.getClientPlayer().getMaxPotentialEnginesStrength());
            case SlaversView slavers -> Briefing.duel(systems.firepower(), slavers.getCannonRequired());
            case SmugglersView smugglers -> Briefing.duel(systems.firepower(), smugglers.getCannonRequired());
            case PiratesView pirates -> Briefing.duel(systems.firepower(), pirates.getCannonRequires());
            case PlanetsView _, AbandonedShipView _, AbandonedStationView _ -> Briefing.days(null, days(card));
            case MeteorSwarmView _ -> hits(card);
            case CombatZoneView zone -> least(zone);
            default -> arrival();
        };
    }

    private Briefing arrival() {
        return Briefing.arrival(mm.getBoardView().getLevel());
    }

    private static int days(CardView card) {
        return switch (card) {
            case PlanetsView planets -> planets.getFlightDays();
            case AbandonedShipView ship -> ship.getFlightDays();
            case AbandonedStationView station -> station.getFlightDays();
            case SlaversView slavers -> slavers.getFlightDays();
            case SmugglersView smugglers -> smugglers.getFlightDays();
            case PiratesView pirates -> pirates.getFlightDays();
            default -> 0;
        };
    }

    private Briefing hits(CardView card) {
        List<HitView> hits = switch (card) {
            case MeteorSwarmView swarm -> swarm.getHits();
            case PiratesView pirates -> pirates.getHits();
            case CombatZoneView zone -> zone.getHits();
            default -> List.of();
        };
        if (hits.isEmpty()) {
            return arrival();
        }
        // Only a swarm is followed from its first rock to its last: elsewhere it is not known which one this is.
        HitTypeView now = card instanceof MeteorSwarmView swarm ? swarm.getComing().map(HitView::getType).orElse(null) : null;
        int which = card instanceof MeteorSwarmView swarm && now != null ? swarm.getCurrentHit() + 1 : 0;
        return Briefing.hits(hits.stream().map(HitView::getType).toList(), now, which);
    }

    /** A combat zone compares three things in turn, and the two cards do it in a different order. */
    private Briefing least(CombatZoneView zone) {
        boolean first = zone.getLevel() == 1;
        return switch (mm.getCombatZonePhase()) {
            case 0 -> first ? least("human", this::crew, "route.leastDays", zone.getFlightDays())
                    : least("firepower", this::cannons, "route.leastDays", zone.getFlightDays());
            case 1 -> least("thrust", this::engines, first ? "route.leastCrew" : "route.leastGoods", zone.getLoss());
            default -> first ? least("firepower", this::cannons, "route.leastHit", zone.getHits().size())
                    : least("human", this::crew, "route.leastHit", zone.getHits().size());
        };
    }

    private Briefing least(String what, Function<PlayerDataView, Float> count, String price, int much) {
        List<MarkerView> flying = mm.getBoardView().getPlayerPositions().stream().map(Pair::getValue0).toList();
        List<PlayerDataView> players = new ArrayList<>(mm.getOtherPlayers());
        players.add(mm.getClientPlayer());
        Map<MarkerView, Float> counts = new EnumMap<>(MarkerView.class);
        for (PlayerDataView player : players) {
            if (flying.contains(player.getMarkerView())) {
                counts.put(player.getMarkerView(), count.apply(player));
            }
        }
        return Briefing.least(what, counts, I18n.get(price, much));
    }

    private float crew(PlayerDataView player) {
        return PlayerPlate.crew(player);
    }

    private float cannons(PlayerDataView player) {
        return player == mm.getClientPlayer() ? systems.firepower() : player.getCannonsStrength();
    }

    private float engines(PlayerDataView player) {
        return player == mm.getClientPlayer() ? systems.thrust() : player.getEnginesStrength();
    }
}
