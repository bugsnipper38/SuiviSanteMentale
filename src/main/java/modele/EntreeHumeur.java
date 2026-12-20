package modele;

import java.time.*;
import java.util.Objects;

public class EntreeHumeur {
  private Integer id;
  private LocalDate entryDate;
  private int score;
  private String comment;
  private Integer userId;

  public EntreeHumeur() {}

  public EntreeHumeur(Integer id, LocalDate entryDate, int score, String comment, Integer userId) {
    this.id = id;
    this.entryDate = entryDate;
    this.score = score;
    this.comment = comment;
    this.userId = userId;
  }

  public Integer getId() {
    return id;
  }

  public void setId(Integer id) {
    this.id = id;
  }

  public LocalDate getEntryDate() {
    return entryDate;
  }

  public void setEntryDate(LocalDate entryDate) {
    this.entryDate = entryDate;
  }

  public int getScore() {
    return score;
  }

  public void setScore(int score) {
    this.score = score;
  }

  public String getComment() {
    return comment;
  }

  public void setComment(String comment) {
    this.comment = comment;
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
    EntreeHumeur other = (EntreeHumeur) object;
    return id != null && Objects.equals(id, other.id);
  }

  @Override
  public int hashCode() {
    return Objects.hashCode(id);
  }
}
