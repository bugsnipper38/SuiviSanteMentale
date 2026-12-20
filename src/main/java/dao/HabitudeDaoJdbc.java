package dao;

import exception.DataAccessException;
import java.sql.*;
import java.time.*;
import java.util.*;
import modele.Habitude;
import outil.DatabaseConnection;

public class HabitudeDaoJdbc implements HabitudeDao {
  private final DatabaseConnection connections;
  private static final String INSERT_SQL =
      "INSERT INTO habitude (nom, description, active, utilisateur_id) VALUES (?, ?, ?, ?)";
  private static final String FIND_BY_ID_SQL = "SELECT * FROM habitude WHERE id = ?";
  private static final String FIND_ALL_SQL = "SELECT * FROM habitude ORDER BY id";
  private static final String UPDATE_SQL =
      "UPDATE habitude SET nom = ?, description = ?, active = ?, utilisateur_id = ? WHERE id = ?";
  private static final String DELETE_SQL = "DELETE FROM habitude WHERE id = ?";

  public HabitudeDaoJdbc(DatabaseConnection connections) {
    this.connections = connections;
  }

  @Override
  public Habitude create(Habitude entity) {
    try (Connection connection = connections.open()) {
      return insert(connection, entity);
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to save data.", cause);
    }
  }

  @Override
  public Optional<Habitude> findById(int id) {
    return query(FIND_BY_ID_SQL, id).stream().findFirst();
  }

  @Override
  public List<Habitude> findAll() {
    return query(FIND_ALL_SQL);
  }

  @Override
  public boolean update(Habitude entity) {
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

  private Habitude insert(Connection connection, Habitude entity) throws SQLException {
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

  private void bindValues(PreparedStatement statement, Habitude entity) throws SQLException {
    statement.setString(1, entity.getName());
    statement.setString(2, entity.getDescription());
    statement.setBoolean(3, entity.isActive());
    statement.setObject(4, entity.getUserId());
  }

  private Habitude read(ResultSet result) throws SQLException {
    return new Habitude(
        result.getObject("id", Integer.class),
        result.getString("nom"),
        result.getString("description"),
        result.getBoolean("active"),
        result.getObject("utilisateur_id", Integer.class));
  }

  private void bind(PreparedStatement statement, Object... parameters) throws SQLException {
    for (int index = 0; index < parameters.length; index++)
      statement.setObject(index + 1, parameters[index]);
  }

  private List<Habitude> query(String sql, Object... parameters) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      bind(statement, parameters);
      try (ResultSet result = statement.executeQuery()) {
        List<Habitude> rows = new ArrayList<>();
        while (result.next()) rows.add(read(result));
        return rows;
      }
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to retrieve data.", cause);
    }
  }

  @Override
  public List<Habitude> findByUser(int userId) {
    return query("SELECT * FROM habitude WHERE utilisateur_id = ? ORDER BY id", userId);
  }

  @Override
  public List<Habitude> findActiveHabits(int userId) {
    return query(
        "SELECT * FROM habitude WHERE utilisateur_id = ? AND active = TRUE ORDER BY id", userId);
  }
}
