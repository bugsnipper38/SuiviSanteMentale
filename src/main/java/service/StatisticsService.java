package service;

import dao.*;
import exception.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import modele.*;

public class StatisticsService {
  final int currentUserId;
  private final Clock clock;
  private final EntreeHumeurDao moods;
  private final HabitudeDao habits;
  private final SuiviHabitudeDao tracking;

  public StatisticsService(
      int currentUserId,
      EntreeHumeurDao moods,
      HabitudeDao habits,
      SuiviHabitudeDao tracking,
      Clock clock) {
    Validation.require(currentUserId > 0, "An authenticated user session is required.");
    Validation.require(clock != null, "A clock is required.");
    this.currentUserId = currentUserId;
    this.clock = clock;
    this.moods = Objects.requireNonNull(moods);
    this.habits = Objects.requireNonNull(habits);
    this.tracking = Objects.requireNonNull(tracking);
  }

  private List<EntreeHumeur> read(LocalDate start, LocalDate end) {
    Validation.period(start, end, clock);
    return moods.findByUserBetweenDates(currentUserId, start, end);
  }

  public OptionalDouble averageMood(LocalDate start, LocalDate end) {
    return read(start, end).stream().mapToInt(EntreeHumeur::getScore).average();
  }

  public OptionalDouble averageOverSevenDays() {
    LocalDate end = LocalDate.now(clock);
    return averageMood(end.minusDays(6), end);
  }

  public OptionalDouble averageOverThirtyDays() {
    LocalDate end = LocalDate.now(clock);
    return averageMood(end.minusDays(29), end);
  }

  public String moodTrend(LocalDate start, LocalDate end) {
    List<EntreeHumeur> entries = read(start, end);
    entries.sort(Comparator.comparing(EntreeHumeur::getEntryDate));

    if (entries.size() < 2) return "stable";
    int difference = entries.get(entries.size() - 1).getScore() - entries.get(0).getScore();
    return difference > 0 ? "up" : difference < 0 ? "down" : "stable";
  }

  private void checkHabit(int habitId) {
    Habitude habit =
        habits.findById(habitId).orElseThrow(() -> new DataNotFoundException("Habit not found."));
    checkOwner(habit.getUserId());
  }

  public double completionRate(int habitId, LocalDate start, LocalDate end) {
    checkHabit(habitId);
    Validation.period(start, end, clock);

    long days = ChronoUnit.DAYS.between(start, end) + 1;
    long completedCount =
        tracking.findByHabitBetweenDates(habitId, start, end).stream()
            .filter(SuiviHabitude::isCompleted)
            .count();
    return 100.0 * completedCount / days;
  }

  public long consecutiveStreak(int habitId, LocalDate endDate) {
    checkHabit(habitId);
    Validation.date(endDate, clock);
    Set<LocalDate> days = new HashSet<>();
    for (SuiviHabitude entry :
        tracking.findByHabitBetweenDates(habitId, LocalDate.of(1000, 1, 1), endDate))
      if (entry.isCompleted()) days.add(entry.getTrackingDate());

    long length = 0;
    LocalDate date = endDate;
    while (days.contains(date)) {
      length++;
      date = date.minusDays(1);
    }
    return length;
  }

  public Optional<EntreeHumeur> bestMoodDay(LocalDate start, LocalDate end) {

    return read(start, end).stream()
        .min(
            Comparator.comparingInt(EntreeHumeur::getScore)
                .reversed()
                .thenComparing(EntreeHumeur::getEntryDate));
  }

  public Optional<EntreeHumeur> worstMoodDay(LocalDate start, LocalDate end) {
    return read(start, end).stream()
        .min(Comparator.comparingInt(EntreeHumeur::getScore).thenComparing(EntreeHumeur::getEntryDate));
  }

  private void checkOwner(Integer ownerId) {
    if (!Objects.equals(ownerId, currentUserId))
      throw new DataNotFoundException("Resource not found for this user.");
  }
}
