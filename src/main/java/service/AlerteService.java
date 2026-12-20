package service;

import dao.*;
import exception.*;
import java.time.*;
import java.util.*;
import modele.*;

public class AlerteService {
  final int currentUserId;
  private final Clock clock;
  private final AlerteDao alerts;
  private final EntreeHumeurDao moods;
  private final RappelDao reminders;

  public AlerteService(
      int currentUserId, AlerteDao alerts, EntreeHumeurDao moods, RappelDao reminders, Clock clock) {
    Validation.require(currentUserId > 0, "An authenticated user session is required.");
    Validation.require(clock != null, "A clock is required.");
    this.currentUserId = currentUserId;
    this.clock = clock;
    this.alerts = Objects.requireNonNull(alerts);
    this.moods = Objects.requireNonNull(moods);
    this.reminders = Objects.requireNonNull(reminders);
  }

  public Alerte getById(int id) {
    Alerte alert =
        alerts.findById(id).orElseThrow(() -> new DataNotFoundException("Alert not found."));
    checkOwner(alert.getUserId());
    return alert;
  }

  private void checkReminder(Integer reminderId) {

    if (reminderId != null) {
      Rappel reminder =
          reminders
              .findById(reminderId)
              .orElseThrow(() -> new DataNotFoundException("Reminder not found."));
      checkOwner(reminder.getUserId());
    }
  }

  private Alerte prepare(String message, Integer reminderId) {
    checkReminder(reminderId);

    return new Alerte(
        null,
        Validation.text(message, 500, "Message"),
        LocalDateTime.now(clock).withNano(0),
        false,
        currentUserId,
        reminderId);
  }

  public Alerte create(String message, Integer reminderId) {
    return alerts.create(prepare(message, reminderId));
  }

  public Alerte update(int id, String message, Integer reminderId) {
    Alerte alert = getById(id);
    Alerte validated = prepare(message, reminderId);
    alert.setMessage(validated.getMessage());
    alert.setReminderId(reminderId);
    save(alert);
    return alert;
  }

  private void save(Alerte alert) {
    if (!alerts.update(alert)) throw new DataNotFoundException("Alert not found.");
  }

  public void markAsRead(int id) {
    Alerte alert = getById(id);
    alert.setRead(true);
    save(alert);
  }

  public List<Alerte> list(boolean unreadOnly) {
    return unreadOnly ? alerts.findUnreadAlerts(currentUserId) : alerts.findByUser(currentUserId);
  }

  public void delete(int id) {
    getById(id);
    if (!alerts.delete(id)) throw new DataNotFoundException("Alert not found.");
  }

  public List<Alerte> checkAutomaticAlerts() {
    LocalDate today = LocalDate.now(clock);
    List<EntreeHumeur> entries =
        moods.findByUserBetweenDates(currentUserId, LocalDate.of(1000, 1, 1), today);
    entries.sort(Comparator.comparing(EntreeHumeur::getEntryDate));
    List<Alerte> result = new ArrayList<>();
    LocalDate episodeStart = null, previousDate = null;
    int length = 0;
    for (EntreeHumeur entry : entries) {

      if (entry.getScore() <= 2) {
        if (previousDate == null || !previousDate.plusDays(1).equals(entry.getEntryDate())) {
          episodeStart = entry.getEntryDate();
          length = 0;
        }
        length++;
        previousDate = entry.getEntryDate();

        if (length == 3)
          result.add(
              alerts.createIfAbsent(
                  prepare(
                      "Low mood for 3 consecutive days: episode from "
                          + episodeStart
                          + " to "
                          + entry.getEntryDate()
                          + ". Take a moment for yourself.",
                      null)));
      } else {
        episodeStart = null;
        previousDate = null;
        length = 0;
      }
    }

    if (!entries.isEmpty()) {
      LocalDate lastDate = entries.get(entries.size() - 1).getEntryDate();
      if (!lastDate.isAfter(today.minusDays(2))) {

        result.add(
            alerts.createIfAbsent(
                prepare("No mood entry for at least 2 days. Last entry: " + lastDate + ".", null)));
      }
    }
    return result;
  }

  private void checkOwner(Integer ownerId) {
    if (!Objects.equals(ownerId, currentUserId))
      throw new DataNotFoundException("Resource not found for this user.");
  }
}
