package dao;

import java.time.*;
import java.util.*;
import modele.SuiviHabitude;

public interface SuiviHabitudeDao {
  SuiviHabitude create(SuiviHabitude entity);

  Optional<SuiviHabitude> findById(int id);

  List<SuiviHabitude> findAll();

  boolean update(SuiviHabitude entity);

  boolean delete(int id);

  Optional<SuiviHabitude> findByHabitAndDate(int habitId, LocalDate date);

  List<SuiviHabitude> findByHabitBetweenDates(int habitId, LocalDate start, LocalDate end);

  List<SuiviHabitude> findByUserAndDate(int userId, LocalDate date);

  List<SuiviHabitude> findByUserBetweenDates(int userId, LocalDate start, LocalDate end);
}
