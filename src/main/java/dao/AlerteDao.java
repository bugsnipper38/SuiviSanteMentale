package dao;

import java.time.*;
import java.util.*;
import modele.Alerte;

public interface AlerteDao {
  Alerte create(Alerte entity);

  Optional<Alerte> findById(int id);

  List<Alerte> findAll();

  boolean update(Alerte entity);

  boolean delete(int id);

  List<Alerte> findByUser(int userId);

  List<Alerte> findUnreadAlerts(int userId);

  Alerte createIfAbsent(Alerte alert);
}
