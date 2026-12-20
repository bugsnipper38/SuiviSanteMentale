package modele;

import java.time.*;
import java.util.Objects;

public class Rappel {
  private Integer id;
  private String title;
  private LocalTime time;
  private boolean active;
  private Integer userId;

  public Rappel() {}

  public Rappel(Integer id, String title, LocalTime time, boolean active, Integer userId) {
    this.id = id;
    this.title = title;
    this.time = time;
    this.active = active;
    this.userId = userId;
  }

  public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public LocalTime getTime() {
    return time;
  }

  public void setTime(LocalTime time) {
    this.time = time;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }

  public Integer getUserId() {
    return userId;
  }

  public void setUserId(Integer userId) {
    this.userId = userId;
  }

  @Override
  public boolean equals(Object object) {
    if (this == object) return true;
    if (object == null || getClass() != object.getClass()) return false;
    Rappel other = (Rappel) object;
    return id != null && Objects.equals(id, other.id);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(id);
  }
}
