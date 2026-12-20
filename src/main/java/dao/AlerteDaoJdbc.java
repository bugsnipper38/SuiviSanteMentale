package dao;

import exception.DataAccessException;
import java.sql.*;
import java.time.*;
import java.util.*;
import modele.Alerte;
import outil.DatabaseConnection;
import outil.AppLogger;

public class AlerteDaoJdbc implements AlerteDao {
  private final DatabaseConnection connections;
  private static final String INSERT_SQL =
      "INSERT INTO alerte (message, date_creation, lue, utilisateur_id, rappel_id) VALUES (?, ?,"
          + " ?, ?, ?)";
  private static final String FIND_BY_ID_SQL = "SELECT * FROM alerte WHERE id = ?";
  private static final String FIND_ALL_SQL = "SELECT * FROM alerte ORDER BY id";
  private static final String UPDATE_SQL =
      "UPDATE alerte SET message = ?, date_creation = ?, lue = ?, utilisateur_id = ?, rappel_id ="
          + " ? WHERE id = ?";
  private static final String DELETE_SQL = "DELETE FROM alerte WHERE id = ?";

  public AlerteDaoJdbc(DatabaseConnection connections) {
    this.connections = connections;
  }

  @Override
  public Alerte create(Alerte entity) {
    try (Connection connection = connections.open()) {
      return insert(connection, entity);
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to save data.", cause);
    }
  }

  @Override
  public Optional<Alerte> findById(int id) {
    return query(FIND_BY_ID_SQL, id).stream().findFirst();
  }

  @Override
  public List<Alerte> findAll() {
    return query(FIND_ALL_SQL);
  }

  @Override
  public boolean update(Alerte entity) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(UPDATE_SQL)) {
      bindValues(statement, entity);
      statement.setInt(6, entity.getId());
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

  private Alerte insert(Connection connection, Alerte entity) throws SQLException {
    try (PreparedStatement statement =
        connection.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
      bindValues(statement, entity);
      statement.executeUpdate();
      try (ResultSet result = statement.getGeneratedKeys()) {
        if (!result.next()) throw new SQLException("No generated identifier was returned.");
        entity.setId(result.getInt(1));
        AppLogger.info(AlerteDaoJdbc.class, "Alert created id=" + entity.getId());
        return entity;
      }
    }
  }

  private void bindValues(PreparedStatement statement, Alerte entity) throws SQLException {
    statement.setString(1, entity.getMessage());
    statement.setObject(2, entity.getCreatedAt());
    statement.setBoolean(3, entity.isRead());
    statement.setObject(4, entity.getUserId());
    statement.setObject(5, entity.getReminderId());
  }

  private Alerte read(ResultSet result) throws SQLException {
    return new Alerte(
        result.getObject("id", Integer.class),
        result.getString("message"),
        result.getObject("date_creation", LocalDateTime.class),
        result.getBoolean("lue"),
        result.getObject("utilisateur_id", Integer.class),
        result.getObject("rappel_id", Integer.class));
  }

  private void bind(PreparedStatement statement, Object... parameters) throws SQLException {
    for (int index = 0; index < parameters.length; index++)
      statement.setObject(index + 1, parameters[index]);
  }

  private List<Alerte> query(String sql, Object... parameters) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      bind(statement, parameters);
      try (ResultSet result = statement.executeQuery()) {
        List<Alerte> rows = new ArrayList<>();
        while (result.next()) rows.add(read(result));
        return rows;
      }
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to retrieve data.", cause);
    }
  }

  @Override
  public List<Alerte> findByUser(int userId) {
    return query(
        "SELECT * FROM alerte WHERE utilisateur_id = ? ORDER BY date_creation DESC, id DESC",
        userId);
  }

  @Override
  public List<Alerte> findUnreadAlerts(int userId) {
    return query(
        "SELECT * FROM alerte WHERE utilisateur_id = ? AND lue = FALSE ORDER BY date_creation DESC,"
            + " id DESC",
        userId);
  }

  @Override
  public Alerte createIfAbsent(Alerte alert) {

    try (Connection connection = connections.open()) {
      connection.setAutoCommit(false);
      try {
        try (PreparedStatement lockStatement =
            connection.prepareStatement("SELECT id FROM utilisateur WHERE id = ? FOR UPDATE")) {
          lockStatement.setInt(1, alert.getUserId());
          try (ResultSet result = lockStatement.executeQuery()) {
            if (!result.next()) throw new SQLException("User not found.");
          }
        }
        try (PreparedStatement statement =
            connection.prepareStatement(
                "SELECT * FROM alerte WHERE utilisateur_id = ? AND message = ? ORDER BY id")) {
          bind(statement, alert.getUserId(), alert.getMessage());
          try (ResultSet result = statement.executeQuery()) {
            if (result.next()) {
              Alerte existing = read(result);
              connection.commit();
              return existing;
            }
          }
        }
        Alerte created = insert(connection, alert);
        connection.commit();
        return created;
      } catch (SQLException cause) {
        connection.rollback();
        throw cause;
      }
    } catch (SQLException cause) {
      throw new exception.DataAccessException("Unable to create the automatic alert.", cause);
    }
  }
}
