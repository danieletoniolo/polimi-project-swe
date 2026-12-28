package it.polimi.ingsw.event.game.clientToServer.spaceship;

import it.polimi.ingsw.event.Requester;
import it.polimi.ingsw.event.type.Event;
import it.polimi.ingsw.event.EventTransceiver;
import it.polimi.ingsw.event.Responder;
import it.polimi.ingsw.event.type.StatusEvent;

import java.io.Serializable;
import java.util.function.Function;

/**
 * This class represents the manage crew member event.
 * @param userID   is the user ID. Only the user know his ID, so the event is not faked.
 * @param mode     is the mode of the event. 0 = add, 1 = remove, 2 = humans in every empty cabin
 * @param crewType is the type of the crew member. 0 = crew, 1 = brown alien, 2 = purple alien
 * @param cabinID  ID of the cabin where the crew member is added or removed; not looked at when mode is 2
 * @author Vittorio Sironi
 */
public record ManageCrewMember(
        String userID,
        int mode,
        int crewType,
        int cabinID
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

    /**
     * This method is used to create a responder for the ManageCrewMember event.
     * @param transceiver is the EventTransceiver that will be used to send the event.
     * @param response    is the function that will be used to create the response event.
     * @return            a Responder for the ManageCrewMember event.
     */
    public static Responder<ManageCrewMember> responder(EventTransceiver transceiver, Function<ManageCrewMember, StatusEvent> response) {
        Responder<ManageCrewMember> responder = new Responder<>(transceiver, ManageCrewMember.class);
        responder.registerListenerStatus(response);
        return responder;
    }

    /**
     * Creates a Requester for the ManageCrewMember event.
     *
     * @param transceiver the EventTransceiver that will be used to send and receive events
     * @param lock        the object used to synchronize and manage responses
     * @return a Requester for the ManageCrewMember event
     */
    public static Requester<ManageCrewMember> requester(EventTransceiver transceiver, Object lock) {
        return new Requester<>(transceiver, lock);
    }
}
