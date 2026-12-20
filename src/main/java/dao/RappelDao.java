package dao;

import java.time.*;
import java.util.*;
import modele.Rappel;

public interface RappelDao {
  Rappel create(Rappel entity);

  Optional<Rappel> findById(int id);

  List<Rappel> findAll();

  boolean update(Rappel entity);

  boolean delete(int id);

  List<Rappel> findByUser(int userId);

  List<Rappel> findActiveReminders(int userId);
}
