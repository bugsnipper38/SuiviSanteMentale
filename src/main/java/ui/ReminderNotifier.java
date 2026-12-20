package ui;

import application.MentalHealthApplication;
import controller.MainController;
import controller.ToastController;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Popup;
import javafx.stage.Window;
import modele.Alerte;
import modele.Rappel;
import outil.AppLogger;
import service.AlerteService;
import service.RappelService;
import session.Session;

/** Polls account reminders while the shell is open; all persistence runs through Async. */
public final class ReminderNotifier {
  private record Delivery(int reminderId, LocalDate date) {}

  private record TickResult(List<Alerte> notices, List<Alerte> automaticAlerts) {}

  private record Toast(Popup popup, PauseTransition delay) {}

  private static final ReminderNotifier INSTANCE = new ReminderNotifier();
  private final Set<Delivery> delivered = ConcurrentHashMap.newKeySet();
  private final List<Toast> toasts = new ArrayList<>();
  private volatile long generation;
  private volatile boolean running;
  private Timeline timeline;
  private boolean busy;
  private Instant lastAutomaticCheck;

  private ReminderNotifier() {}

  public static ReminderNotifier getInstance() {
    return INSTANCE;
  }

  public void start() {
    stop();
    if (Session.getInstance().getUser() == null) return;
    running = true;
    timeline = new Timeline(new KeyFrame(javafx.util.Duration.seconds(30), event -> tick()));
    timeline.setCycleCount(Timeline.INDEFINITE);
    timeline.play();
    tick();
  }

  public void stop() {
    running = false;
    generation++;
    busy = false;
    lastAutomaticCheck = null;
    if (timeline != null) {
      timeline.stop();
      timeline = null;
    }
    for (Toast toast : List.copyOf(toasts)) {
      toast.delay().stop();
      toast.popup().hide();
    }
    toasts.clear();
    delivered.clear();
  }

  private boolean isCurrent(long expectedGeneration, int userId) {
    var user = Session.getInstance().getUser();
    return running && expectedGeneration == generation && user != null && user.getId() == userId;
  }

  private void tick() {
    if (!running || busy || Session.getInstance().getUser() == null) return;
    long expectedGeneration = generation;
    int userId = Session.getInstance().getUser().getId();
    RappelService reminders = Session.getInstance().getReminders();
    AlerteService alerts = Session.getInstance().getAlerts();
    LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
    Instant instant = Instant.now();
    boolean automaticDue =
        lastAutomaticCheck == null
            || Duration.between(lastAutomaticCheck, instant).compareTo(Duration.ofMinutes(30)) >= 0;
    busy = true;
    Async.run(
        null,
        null,
        null,
        () -> collect(reminders, alerts, now, automaticDue, expectedGeneration, userId),
        result -> {
          if (!isCurrent(expectedGeneration, userId)) return;
          busy = false;
          if (automaticDue) lastAutomaticCheck = instant;
          for (Alerte alert : result.notices()) showToast(alert.getMessage());
          MainController.refreshBadge();
        },
        error -> {
          if (isCurrent(expectedGeneration, userId)) busy = false;
        });
  }

  private TickResult collect(
      RappelService reminders,
      AlerteService alerts,
      LocalDateTime now,
      boolean automaticDue,
      long expectedGeneration,
      int userId) {
    if (!isCurrent(expectedGeneration, userId)) return new TickResult(List.of(), List.of());
    delivered.removeIf(key -> key.date().isBefore(now.toLocalDate().minusDays(1)));
    List<Rappel> active = reminders.list(true);
    List<Alerte> existing = alerts.list(false);
    List<Alerte> automatic = List.of();
    if (automaticDue && isCurrent(expectedGeneration, userId)) {
      Set<Integer> previousIds = new HashSet<>();
      existing.forEach(alert -> previousIds.add(alert.getId()));
      automatic =
          alerts.checkAutomaticAlerts().stream()
              .filter(alert -> !previousIds.contains(alert.getId()))
              .toList();
      for (Alerte alert : automatic)
        AppLogger.info(ReminderNotifier.class, "Automatic alert created id=" + alert.getId());
    }
    List<Alerte> notices = new ArrayList<>();
    for (Rappel reminder : active) {
      if (!isCurrent(expectedGeneration, userId) || Thread.currentThread().isInterrupted()) break;
      LocalDateTime scheduled =
          now.toLocalDate().atTime(reminder.getTime()).truncatedTo(ChronoUnit.MINUTES);
      // A 23:59 reminder may still be due at 00:00 on the following day.
      if (scheduled.isAfter(now)) scheduled = scheduled.minusDays(1);
      long delay = ChronoUnit.MINUTES.between(scheduled, now);
      if (delay < 0 || delay > 1) continue;
      Delivery key = new Delivery(reminder.getId(), scheduled.toLocalDate());
      if (delivered.contains(key)) continue;
      String message =
          "Rappel : "
              + reminder.getTitle()
              + " ("
              + scheduled.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
              + ")";
      boolean exists = existing.stream().anyMatch(alert -> message.equals(alert.getMessage()));
      if (!exists && isCurrent(expectedGeneration, userId)) {
        Alerte created = alerts.create(message, reminder.getId());
        AppLogger.info(
            ReminderNotifier.class,
            "Reminder triggered reminderId=" + reminder.getId() + " alertId=" + created.getId());
        if (isCurrent(expectedGeneration, userId)) notices.add(created);
      }
      if (isCurrent(expectedGeneration, userId)) delivered.add(key);
    }
    return new TickResult(List.copyOf(notices), automatic);
  }

  private void showToast(String message) {
    Window owner = MentalHealthApplication.getWindow();
    if (owner == null || !owner.isShowing()) return;
    try {
      FXMLLoader loader =
          new FXMLLoader(ReminderNotifier.class.getResource("/fxml/reminder-toast.fxml"));
      Parent content = loader.load();
      ((ToastController) loader.getController()).setMessage(message);
      content
          .getStylesheets()
          .add(ReminderNotifier.class.getResource("/css/app.css").toExternalForm());
      Popup popup = new Popup();
      popup.setAutoFix(true);
      popup.getContent().add(content);
      popup.show(owner);
      content.applyCss();
      content.autosize();
      PauseTransition delay = new PauseTransition(javafx.util.Duration.seconds(6));
      Toast toast = new Toast(popup, delay);
      toasts.add(toast);
      positionToasts(owner);
      delay.setOnFinished(
          event -> {
            popup.hide();
            toasts.remove(toast);
            positionToasts(owner);
          });
      delay.play();
    } catch (IOException error) {
      AppLogger.warning(ReminderNotifier.class, "Toast loading failed", error);
      MainController.reportError(
          "La notification n’a pas pu être affichée. Consultez la page Alertes.");
    }
  }

  private void positionToasts(Window owner) {
    double bottom = owner.getY() + owner.getHeight() - 24;
    for (Toast toast : toasts) {
      Popup popup = toast.popup();
      bottom -= popup.getHeight();
      popup.setX(owner.getX() + owner.getWidth() - popup.getWidth() - 24);
      popup.setY(bottom);
      bottom -= 8;
    }
  }
}
