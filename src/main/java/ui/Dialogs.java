package ui;

import application.MentalHealthApplication;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;

public final class Dialogs {
  private Dialogs() {}

  public static boolean confirm(String title, String text, String action) {
    ButtonType accept = new ButtonType(action, ButtonData.OK_DONE),
        cancel = new ButtonType("Annuler", ButtonData.CANCEL_CLOSE);
    javafx.scene.control.Alert dialog =
        new javafx.scene.control.Alert(
            javafx.scene.control.Alert.AlertType.CONFIRMATION, text, cancel, accept);
    dialog.setTitle(title);
    dialog.setHeaderText(title);
    dialog.initOwner(MentalHealthApplication.getWindow());
    dialog
        .getDialogPane()
        .getStylesheets()
        .add(Dialogs.class.getResource("/css/app.css").toExternalForm());
    dialog.getDialogPane().lookupButton(accept).getStyleClass().add("danger");
    return dialog.showAndWait().orElse(cancel) == accept;
  }

  public static void error(String title, Throwable cause) {
    javafx.scene.control.Alert dialog =
        new javafx.scene.control.Alert(
            javafx.scene.control.Alert.AlertType.ERROR,
            ErrorMapper.toFrench(cause),
            new ButtonType("Fermer", ButtonData.CANCEL_CLOSE));
    dialog.setTitle(title);
    dialog.setHeaderText(title);
    dialog.initOwner(MentalHealthApplication.getWindow());
    dialog
        .getDialogPane()
        .getStylesheets()
        .add(Dialogs.class.getResource("/css/app.css").toExternalForm());
    dialog.showAndWait();
  }
}
