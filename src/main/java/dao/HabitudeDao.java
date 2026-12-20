package dao;

import java.time.*;
import java.util.*;
import modele.Habitude;

public interface HabitudeDao {
  Habitude create(Habitude entity);

  Optional<Habitude> findById(int id);

  List<Habitude> findAll();

  boolean update(Habitude entity);

  boolean delete(int id);

  List<Habitude> findByUser(int userId);

  List<Habitude> findActiveHabits(int userId);
}
