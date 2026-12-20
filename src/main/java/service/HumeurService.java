package service;

import dao.*;
import exception.*;
import java.time.*;
import java.util.*;
import modele.*;

public class HumeurService {
  final int currentUserId;
  private final Clock clock;
  private final EntreeHumeurDao moods;
  private final AlerteService alerts;

  public HumeurService(int currentUserId, EntreeHumeurDao moods, AlerteService alerts, Clock clock) {
    Validation.require(currentUserId > 0, "An authenticated user session is required.");
    Validation.require(clock != null, "A clock is required.");
    this.currentUserId = currentUserId;
    this.clock = clock;
    this.moods = Objects.requireNonNull(moods);
    this.alerts = Objects.requireNonNull(alerts);
    Validation.require(
        alerts.currentUserId == currentUserId, "Services must share the same user session.");
  }

  public EntreeHumeur getById(int id) {
    EntreeHumeur entry =
        moods.findById(id).orElseThrow(() -> new DataNotFoundException("Mood entry not found."));
    checkOwner(entry.getUserId());
    return entry;
  }

  private void validate(LocalDate date, int score) {
    Validation.date(date, clock);

    Validation.require(score >= 1 && score <= 5, "The mood score must be between 1 and 5.");
  }

  public EntreeHumeur create(LocalDate date, int score, String comment) {
    validate(date, score);

    if (moods.findByUserAndDate(currentUserId, date).isPresent())
      throw new DuplicateException("A mood entry already exists for this date.");
    EntreeHumeur entry;
    try {
      entry = moods.create(new EntreeHumeur(null, date, score, comment, currentUserId));
    } catch (DataAccessException cause) {
      throw Validation.translateDuplicate(cause, "A mood entry already exists for this date.");
    }
    alerts.checkAutomaticAlerts();
    return entry;
  }

  public EntreeHumeur update(int id, LocalDate date, int score, String comment) {
    EntreeHumeur entry = getById(id);
    validate(date, score);
    Optional<EntreeHumeur> existing = moods.findByUserAndDate(currentUserId, date);

    if (existing.isPresent() && !Objects.equals(existing.get().getId(), id))
      throw new DuplicateException("A mood entry already exists for this date.");
    entry.setEntryDate(date);
    entry.setScore(score);
    entry.setComment(comment);
    try {
      if (!moods.update(entry)) throw new DataNotFoundException("Mood entry not found.");
    } catch (DataAccessException cause) {
      throw Validation.translateDuplicate(cause, "A mood entry already exists for this date.");
    }
    alerts.checkAutomaticAlerts();
    return entry;
  }

  public List<EntreeHumeur> list(LocalDate start, LocalDate end) {
    Validation.period(start, end, clock);
    return moods.findByUserBetweenDates(currentUserId, start, end);
  }

  public void delete(int id) {
    getById(id);
    if (!moods.delete(id)) throw new DataNotFoundException("Mood entry not found.");
  }

  private void checkOwner(Integer ownerId) {
    if (!Objects.equals(ownerId, currentUserId))
      throw new DataNotFoundException("Resource not found for this user.");
  }
}
