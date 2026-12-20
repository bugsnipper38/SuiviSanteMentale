package application;

import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import outil.AppLogger;
import session.Session;
import ui.Async;
import ui.Dialogs;
import ui.ReminderNotifier;

public class MentalHealthApplication extends Application {
  private static Stage window;

  @Override
  public void start(Stage stage) throws IOException {
    AppLogger.initialize();
    Locale.setDefault(Locale.FRANCE);
    window = stage;
    Parent root =
        FXMLLoader.load(Objects.requireNonNull(getClass().getResource("/fxml/login.fxml")));
    Scene scene = new Scene(root, 1120, 760);
    scene
        .getStylesheets()
        .add(Objects.requireNonNull(getClass().getResource("/css/app.css")).toExternalForm());
    stage.setScene(scene);
    stage.setTitle("Suivi de santé mentale");
    stage.setMinWidth(980);
    stage.setMinHeight(640);
    stage.setOnCloseRequest(
        event -> {
          ReminderNotifier.getInstance().stop();
          Async.cancelAll();
          Session.getInstance().logout();
        });
    stage.show();
  }

  public static Stage getWindow() {
    return window;
  }

  public static void show(String screen) {
    try {
      Parent root =
          FXMLLoader.load(
              Objects.requireNonNull(
                  MentalHealthApplication.class.getResource("/fxml/" + screen + ".fxml")));
      window.getScene().setRoot(root);
    } catch (IOException | RuntimeException cause) {
      AppLogger.warning(MentalHealthApplication.class, "Screen loading failed: " + screen, cause);
      Dialogs.error("L’écran ne peut pas être ouvert.", cause);
    }
  }

  public static void logout() {
    if (Session.getInstance().getUser() != null)
      AppLogger.info(
          MentalHealthApplication.class,
          "Logout userId=" + Session.getInstance().getUser().getId());
    ReminderNotifier.getInstance().stop();
    Async.cancelAll();
    Session.getInstance().logout();
    show("login");
  }

  @Override
  public void stop() {
    if (Session.getInstance().getUser() != null)
      AppLogger.info(
          MentalHealthApplication.class,
          "Application closed userId=" + Session.getInstance().getUser().getId());
    ReminderNotifier.getInstance().stop();
    Async.shutdown();
    Session.getInstance().logout();
    AppLogger.close();
  }
}
