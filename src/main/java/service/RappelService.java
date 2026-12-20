package service;

import dao.*;
import exception.*;
import java.time.*;
import java.util.*;
import modele.*;

public class RappelService {
  final int currentUserId;
  private final Clock clock;
  private final RappelDao reminders;

  public RappelService(int currentUserId, RappelDao reminders, Clock clock) {
    Validation.require(currentUserId > 0, "An authenticated user session is required.");
    Validation.require(clock != null, "A clock is required.");
    this.currentUserId = currentUserId;
    this.clock = clock;
    this.reminders = Objects.requireNonNull(reminders);
  }

  private void validateTime(LocalTime time) {

    Validation.require(time != null, "A reminder time is required.");
    Validation.require(
        time.getNano() == 0, "The time must use whole seconds, without fractional seconds.");
  }

  public Rappel getById(int id) {
    Rappel reminder =
        reminders.findById(id).orElseThrow(() -> new DataNotFoundException("Reminder not found."));
    checkOwner(reminder.getUserId());
    return reminder;
  }

  public Rappel create(String title, LocalTime time) {
    validateTime(time);
    return reminders.create(
        new Rappel(null, Validation.text(title, 150, "Title"), time, true, currentUserId));
  }

  public Rappel update(int id, String title, LocalTime time) {
    Rappel reminder = getById(id);
    validateTime(time);
    reminder.setTitle(Validation.text(title, 150, "Title"));
    reminder.setTime(time);
    save(reminder);
    return reminder;
  }

  private void save(Rappel reminder) {
    if (!reminders.update(reminder)) throw new DataNotFoundException("Reminder not found.");
  }

  public void setActive(int id, boolean active) {
    Rappel reminder = getById(id);
    reminder.setActive(active);
    save(reminder);
  }

  public List<Rappel> list(boolean activeOnly) {
    return activeOnly
        ? reminders.findActiveReminders(currentUserId)
        : reminders.findByUser(currentUserId);
  }

  public void delete(int id) {
    getById(id);
    if (!reminders.delete(id)) throw new DataNotFoundException("Reminder not found.");
  }

  private void checkOwner(Integer ownerId) {
    if (!Objects.equals(ownerId, currentUserId))
      throw new DataNotFoundException("Resource not found for this user.");
  }
}
