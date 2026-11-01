package it.polimi.ingsw.view.gui;

/**
 * Enum representing the different scenes in the GUI.
 */
enum GuiScene {
    CONNECT("/fxml/screens/connect.fxml"),
    LOGIN("/fxml/screens/login.fxml"),
    MENU("/fxml/screens/menu.fxml"),
    LOBBY("/fxml/screens/lobby.fxml"),
    BUILDING("/fxml/screens/building.fxml"),
    VALIDATION("/fxml/screens/validation.fxml"),
    CREW("/fxml/screens/crew.fxml"),
    CARDS("/fxml/screens/cardsGame.fxml"),
    REWARD("/fxml/screens/reward.fxml");

    final String fxml;

    GuiScene(String fxml) {
        this.fxml = fxml;
    }
}
