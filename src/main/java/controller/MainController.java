package controller;

import application.MentalHealthApplication;
import java.io.IOException;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import outil.AppLogger;
import session.Session;
import ui.Async;
import ui.ReminderNotifier;

public class MainController {
  private static MainController active;
  @FXML private StackPane content;
  @FXML private Label userName, alertBadge, mainError;
  @FXML private ToggleButton moodNav, habitNav, reminderNav, alertNav, statsNav, profileNav;

  @FXML
  private void initialize() {
    active = this;
    refreshName();
    showMood();
    refreshBadge();
    ReminderNotifier.getInstance().start();
  }

  private void navigate(String name, ToggleButton selected) {
    selected.setSelected(true);
    Async.message(mainError, "");
    try {
      Parent root =
          FXMLLoader.load(
              Objects.requireNonNull(getClass().getResource("/fxml/" + name + ".fxml")));
      content.getChildren().setAll(root);
    } catch (IOException | RuntimeException error) {
      AppLogger.warning(MainController.class, "Screen loading failed: " + name, error);
      Async.message(
          mainError, "Impossible de charger cet écran. Fermez puis relancez l’application.");
    }
  }

  @FXML
  public void showMood() {
    navigate("mood", moodNav);
  }

  @FXML
  private void showHabits() {
    navigate("habits", habitNav);
  }

  @FXML
  private void showReminders() {
    navigate("reminders", reminderNav);
  }

  @FXML
  private void showAlerts() {
    navigate("alerts", alertNav);
  }

  @FXML
  private void showStats() {
    navigate("stats", statsNav);
  }

  @FXML
  private void showProfile() {
    navigate("profile", profileNav);
  }

  @FXML
  private void logout() {
    active = null;
    MentalHealthApplication.logout();
  }

  public static void refreshBadge() {
    MainController current = active;
    if (current == null || Session.getInstance().getUser() == null) return;
    var alerts = Session.getInstance().getAlerts();
    Async.run(
        null,
        null,
        current.mainError,
        () -> alerts.list(true).size(),
        count -> {
          current.alertBadge.setText(Integer.toString(count));
          current.alertBadge.setVisible(count > 0);
          current.alertBadge.setManaged(count > 0);
        });
  }

  public static void reportError(String message) {
    if (active != null) Async.message(active.mainError, message);
  }

  public static void refreshName() {
    if (active != null && Session.getInstance().getUser() != null)
      active.userName.setText(Session.getInstance().getUser().getName());
  }

  public static void openMood() {
    if (active != null) active.showMood();
  }
}
