package modele;

import java.time.*;
import java.util.Objects;

public class Alerte {
  private Integer id;
  private String message;
  private LocalDateTime createdAt;
  private boolean read;
  private Integer userId;
  private Integer reminderId;

  public Alerte() {}

  public Alerte(
      Integer id,
      String message,
      LocalDateTime createdAt,
      boolean read,
      Integer userId,
      Integer reminderId) {
    this.id = id;
    this.message = message;
    this.createdAt = createdAt;
    this.read = read;
    this.userId = userId;
    this.reminderId = reminderId;
  }

  public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }

  public boolean isRead() {
    return read;
  }

  public void setRead(boolean read) {
    this.read = read;
  }

  public Integer getUserId() {
    return userId;
  }

  public void setUserId(Integer userId) {
    this.userId = userId;
  }

  public Integer getReminderId() {
    return reminderId;
  }

  public void setReminderId(Integer reminderId) {
    this.reminderId = reminderId;
  }

  @Override
  public boolean equals(Object object) {
    if (this == object) return true;
    if (object == null || getClass() != object.getClass()) return false;
    Alerte other = (Alerte) object;
    return id != null && Objects.equals(id, other.id);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(id);
  }
}
