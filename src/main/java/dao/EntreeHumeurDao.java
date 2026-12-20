package dao;

import java.time.*;
import java.util.*;
import modele.EntreeHumeur;

public interface EntreeHumeurDao {
  EntreeHumeur create(EntreeHumeur entity);

  Optional<EntreeHumeur> findById(int id);

  List<EntreeHumeur> findAll();

  boolean update(EntreeHumeur entity);

  boolean delete(int id);

  Optional<EntreeHumeur> findByUserAndDate(int userId, LocalDate date);

  List<EntreeHumeur> findByUserBetweenDates(int userId, LocalDate start, LocalDate end);
}
