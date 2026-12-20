package dao;

import exception.DataAccessException;
import java.sql.*;
import java.time.*;
import java.util.*;
import modele.Utilisateur;
import outil.DatabaseConnection;

public class UtilisateurDaoJdbc implements UtilisateurDao {
  private final DatabaseConnection connections;
  private static final String INSERT_SQL =
      "INSERT INTO utilisateur (nom, email, mot_de_passe_hash) VALUES (?, ?, ?)";
  private static final String FIND_BY_ID_SQL = "SELECT * FROM utilisateur WHERE id = ?";
  private static final String FIND_ALL_SQL = "SELECT * FROM utilisateur ORDER BY id";
  private static final String UPDATE_SQL =
      "UPDATE utilisateur SET nom = ?, email = ?, mot_de_passe_hash = ? WHERE id = ?";
  private static final String DELETE_SQL = "DELETE FROM utilisateur WHERE id = ?";

  public UtilisateurDaoJdbc(DatabaseConnection connections) {
    this.connections = connections;
  }

  @Override
  public Utilisateur create(Utilisateur entity) {
    try (Connection connection = connections.open()) {
      return insert(connection, entity);
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to save data.", cause);
    }
  }

  @Override
  public Optional<Utilisateur> findById(int id) {
    return query(FIND_BY_ID_SQL, id).stream().findFirst();
  }

  @Override
  public List<Utilisateur> findAll() {
    return query(FIND_ALL_SQL);
  }

  @Override
  public boolean update(Utilisateur entity) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
      bindValues(statement, entity);
      statement.setInt(4, entity.getId());
      return statement.executeUpdate() > 0;
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to update data.", cause);
    }
  }

  @Override
  public boolean delete(int id) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(DELETE_SQL)) {
      statement.setInt(1, id);
      return statement.executeUpdate() > 0;
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to delete data.", cause);
    }
  }

  private Utilisateur insert(Connection connection, Utilisateur entity) throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
      bindValues(statement, entity);
      statement.executeUpdate();
      try (ResultSet result = statement.getGeneratedKeys()) {
        if (!result.next()) throw new SQLException("No generated identifier was returned.");
        entity.setId(result.getInt(1));
        return entity;
      }
    }
  }

  private void bindValues(PreparedStatement statement, Utilisateur entity) throws SQLException {
    statement.setString(1, entity.getName());
    statement.setString(2, entity.getEmail());
    statement.setString(3, entity.getPasswordHash());
  }

  private Utilisateur read(ResultSet result) throws SQLException {
    return new Utilisateur(
        result.getObject("id", Integer.class),
        result.getString("nom"),
        result.getString("email"),
        result.getString("mot_de_passe_hash"));
  }

  private void bind(PreparedStatement statement, Object... parameters) throws SQLException {
    for (int index = 0; index < parameters.length; index++)
      statement.setObject(index + 1, parameters[index]);
  }

  private List<Utilisateur> query(String sql, Object... parameters) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      bind(statement, parameters);
      try (ResultSet result = statement.executeQuery()) {
        List<Utilisateur> rows = new ArrayList<>();
        while (result.next()) rows.add(read(result));
        return rows;
      }
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to retrieve data.", cause);
    }
  }

  @Override
  public Optional<Utilisateur> findByEmail(String email) {
    return query("SELECT * FROM utilisateur WHERE email = ?", email).stream().findFirst();
  }
}
