package dao;

import exception.DataAccessException;
import java.sql.*;
import java.time.*;
import java.util.*;
import modele.Rappel;
import outil.DatabaseConnection;

public class RappelDaoJdbc implements RappelDao {
  private final DatabaseConnection connections;
  private static final String INSERT_SQL =
      "INSERT INTO rappel (titre, heure, actif, utilisateur_id) VALUES (?, ?, ?, ?)";
  private static final String FIND_BY_ID_SQL = "SELECT * FROM rappel WHERE id = ?";
  private static final String FIND_ALL_SQL = "SELECT * FROM rappel ORDER BY id";
  private static final String UPDATE_SQL =
      "UPDATE rappel SET titre = ?, heure = ?, actif = ?, utilisateur_id = ? WHERE id = ?";
  private static final String DELETE_SQL = "DELETE FROM rappel WHERE id = ?";

  public RappelDaoJdbc(DatabaseConnection connections) {
    this.connections = connections;
  }

  @Override
  public Rappel create(Rappel entity) {
    try (Connection connection = connections.open()) {
      return insert(connection, entity);
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to save data.", cause);
    }
  }

  @Override
  public Optional<Rappel> findById(int id) {
    return query(FIND_BY_ID_SQL, id).stream().findFirst();
  }

  @Override
  public List<Rappel> findAll() {
    return query(FIND_ALL_SQL);
  }

  @Override
  public boolean update(Rappel entity) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
      bindValues(statement, entity);
      statement.setInt(5, entity.getId());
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

  private Rappel insert(Connection connection, Rappel entity) throws SQLException {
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

  private void bindValues(PreparedStatement statement, Rappel entity) throws SQLException {
    statement.setString(1, entity.getTitle());
    statement.setObject(2, entity.getTime());
    statement.setBoolean(3, entity.isActive());
    statement.setObject(4, entity.getUserId());
  }

  private Rappel read(ResultSet result) throws SQLException {
    return new Rappel(
        result.getObject("id", Integer.class),
        result.getString("titre"),
        result.getObject("heure", LocalTime.class),
        result.getBoolean("actif"),
        result.getObject("utilisateur_id", Integer.class));
  }

  private void bind(PreparedStatement statement, Object... parameters) throws SQLException {
    for (int index = 0; index < parameters.length; index++)
      statement.setObject(index + 1, parameters[index]);
  }

  private List<Rappel> query(String sql, Object... parameters) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      bind(statement, parameters);
      try (ResultSet result = statement.executeQuery()) {
        List<Rappel> rows = new ArrayList<>();
        while (result.next()) rows.add(read(result));
        return rows;
      }
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to retrieve data.", cause);
    }
  }

  @Override
  public List<Rappel> findByUser(int userId) {
    return query("SELECT * FROM rappel WHERE utilisateur_id = ? ORDER BY heure", userId);
  }

  @Override
  public List<Rappel> findActiveReminders(int userId) {
    return query(
        "SELECT * FROM rappel WHERE utilisateur_id = ? AND actif = TRUE ORDER BY heure", userId);
  }
}
