package service;

import dao.*;
import exception.*;
import java.time.*;
import java.util.*;
import modele.*;

public class HabitudeService {
  final int currentUserId;
  private final Clock clock;
  private final HabitudeDao habits;
  private final SuiviHabitudeDao tracking;

  public HabitudeService(int currentUserId, HabitudeDao habits, SuiviHabitudeDao tracking, Clock clock) {
    Validation.require(currentUserId > 0, "An authenticated user session is required.");
    Validation.require(clock != null, "A clock is required.");
    this.currentUserId = currentUserId;
    this.clock = clock;
    this.habits = Objects.requireNonNull(habits);
    this.tracking = Objects.requireNonNull(tracking);
  }

  public Habitude getById(int id) {
    Habitude habit =
        habits.findById(id).orElseThrow(() -> new DataNotFoundException("Habit not found."));
    checkOwner(habit.getUserId());
    return habit;
  }

  public Habitude create(String name, String description) {

    return habits.create(
        new Habitude(
            null, Validation.text(name, 100, "Habit name"), description, true, currentUserId));
  }

  public Habitude update(int id, String name, String description) {
    Habitude habit = getById(id);
    habit.setName(Validation.text(name, 100, "Habit name"));
    habit.setDescription(description);
    save(habit);
    return habit;
  }

  private void save(Habitude habit) {
    if (!habits.update(habit)) throw new DataNotFoundException("Habit not found.");
  }

  public void setActive(int id, boolean active) {
    Habitude habit = getById(id);
    habit.setActive(active);
    save(habit);
  }

  public void delete(int id) {

    setActive(id, false);
  }

  public List<Habitude> list(boolean activeOnly) {
    return activeOnly ? habits.findActiveHabits(currentUserId) : habits.findByUser(currentUserId);
  }

  private void validateTracking(int habitId, LocalDate date) {
    Habitude habit = getById(habitId);
    Validation.date(date, clock);

    Validation.require(habit.isActive(), "This habit is inactive.");
  }

  public SuiviHabitude getTrackingById(int id) {
    SuiviHabitude entry =
        tracking
            .findById(id)
            .orElseThrow(() -> new DataNotFoundException("Habit tracking entry not found."));
    getById(entry.getHabitId());
    return entry;
  }

  public SuiviHabitude recordTracking(int habitId, LocalDate date, boolean completed) {
    validateTracking(habitId, date);

    if (tracking.findByHabitAndDate(habitId, date).isPresent())
      throw new DuplicateException("This habit already has a tracking entry for this date.");
    try {
      return tracking.create(new SuiviHabitude(null, date, completed, habitId));
    } catch (DataAccessException cause) {
      throw Validation.translateDuplicate(
          cause, "This habit already has a tracking entry for this date.");
    }
  }

  public SuiviHabitude updateTracking(int id, boolean completed) {
    SuiviHabitude entry = getTrackingById(id);
    validateTracking(entry.getHabitId(), entry.getTrackingDate());
    entry.setCompleted(completed);
    if (!tracking.update(entry)) throw new DataNotFoundException("Habit tracking entry not found.");
    return entry;
  }

  public void deleteTracking(int id) {
    getTrackingById(id);
    if (!tracking.delete(id)) throw new DataNotFoundException("Habit tracking entry not found.");
  }

  public List<SuiviHabitude> listTracking(int habitId, LocalDate start, LocalDate end) {
    getById(habitId);
    Validation.period(start, end, clock);
    return tracking.findByHabitBetweenDates(habitId, start, end);
  }

  private void checkOwner(Integer ownerId) {
    if (!Objects.equals(ownerId, currentUserId))
      throw new DataNotFoundException("Resource not found for this user.");
  }
}
