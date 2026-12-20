package dao;

import java.time.*;
import java.util.*;
import modele.Utilisateur;

public interface UtilisateurDao {
  Utilisateur create(Utilisateur entity);

  Optional<Utilisateur> findById(int id);

  List<Utilisateur> findAll();

  boolean update(Utilisateur entity);

  boolean delete(int id);

  Optional<Utilisateur> findByEmail(String email);
}
