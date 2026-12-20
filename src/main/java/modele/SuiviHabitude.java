package modele;

import java.time.*;
import java.util.Objects;

public class SuiviHabitude {
  private Integer id;
  private LocalDate trackingDate;
  private boolean completed;
  private Integer habitId;

  public SuiviHabitude() {}

  public SuiviHabitude(Integer id, LocalDate trackingDate, boolean completed, Integer habitId) {
    this.id = id;
    this.trackingDate = trackingDate;
    this.completed = completed;
    this.habitId = habitId;
  }

  public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public LocalDate getTrackingDate() {
    return trackingDate;
  }

  public void setTrackingDate(LocalDate trackingDate) {
    this.trackingDate = trackingDate;
  }

  public boolean isCompleted() {
    return completed;
  }

  public void setCompleted(boolean completed) {
    this.completed = completed;
  }

  public Integer getHabitId() {
    return habitId;
  }

  public void setHabitId(Integer habitId) {
    this.habitId = habitId;
  }

  @Override
  public boolean equals(Object object) {
    if (this == object) return true;
    if (object == null || getClass() != object.getClass()) return false;
    SuiviHabitude other = (SuiviHabitude) object;
    return id != null && Objects.equals(id, other.id);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(id);
  }
}
