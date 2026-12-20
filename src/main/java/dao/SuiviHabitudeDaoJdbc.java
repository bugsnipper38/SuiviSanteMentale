package dao;

import exception.DataAccessException;
import java.sql.*;
import java.time.*;
import java.util.*;
import modele.SuiviHabitude;
import outil.DatabaseConnection;

public class SuiviHabitudeDaoJdbc implements SuiviHabitudeDao {
  private final DatabaseConnection connections;
  private static final String INSERT_SQL =
      "INSERT INTO suivi_habitude (date_suivi, realisee, habitude_id) VALUES (?, ?, ?)";
  private static final String FIND_BY_ID_SQL = "SELECT * FROM suivi_habitude WHERE id = ?";
  private static final String FIND_ALL_SQL = "SELECT * FROM suivi_habitude ORDER BY id";
  private static final String UPDATE_SQL =
      "UPDATE suivi_habitude SET date_suivi = ?, realisee = ?, habitude_id = ? WHERE id = ?";
  private static final String DELETE_SQL = "DELETE FROM suivi_habitude WHERE id = ?";

  public SuiviHabitudeDaoJdbc(DatabaseConnection connections) {
    this.connections = connections;
  }

  @Override
  public SuiviHabitude create(SuiviHabitude entity) {
    try (Connection connection = connections.open()) {
      return insert(connection, entity);
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to save data.", cause);
    }
  }

  @Override
  public Optional<SuiviHabitude> findById(int id) {
    return query(FIND_BY_ID_SQL, id).stream().findFirst();
  }

  @Override
  public List<SuiviHabitude> findAll() {
    return query(FIND_ALL_SQL);
  }

  @Override
  public boolean update(SuiviHabitude entity) {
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

  private SuiviHabitude insert(Connection connection, SuiviHabitude entity) throws SQLException {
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

  private void bindValues(PreparedStatement statement, SuiviHabitude entity) throws SQLException {
    statement.setObject(1, entity.getTrackingDate());
    statement.setBoolean(2, entity.isCompleted());
    statement.setObject(3, entity.getHabitId());
  }

  private SuiviHabitude read(ResultSet result) throws SQLException {
    return new SuiviHabitude(
        result.getObject("id", Integer.class),
        result.getObject("date_suivi", LocalDate.class),
        result.getBoolean("realisee"),
        result.getObject("habitude_id", Integer.class));
  }

  private void bind(PreparedStatement statement, Object... parameters) throws SQLException {
    for (int index = 0; index < parameters.length; index++)
      statement.setObject(index + 1, parameters[index]);
  }

  private List<SuiviHabitude> query(String sql, Object... parameters) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      bind(statement, parameters);
      try (ResultSet result = statement.executeQuery()) {
        List<SuiviHabitude> rows = new ArrayList<>();
        while (result.next()) rows.add(read(result));
        return rows;
      }
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to retrieve data.", cause);
    }
  }

  @Override
  public Optional<SuiviHabitude> findByHabitAndDate(int habitId, LocalDate date) {
    return query(
            "SELECT * FROM suivi_habitude WHERE habitude_id = ? AND date_suivi = ?", habitId, date)
        .stream()
        .findFirst();
  }

  @Override
  public List<SuiviHabitude> findByHabitBetweenDates(int habitId, LocalDate start, LocalDate end) {
    return query(
        "SELECT * FROM suivi_habitude WHERE habitude_id = ? AND date_suivi BETWEEN ? AND ? ORDER BY"
            + " date_suivi",
        habitId,
        start,
        end);
  }

  @Override
  public List<SuiviHabitude> findByUserAndDate(int userId, LocalDate date) {
    return query(
        "SELECT s.* FROM suivi_habitude s JOIN habitude h ON h.id = s.habitude_id WHERE"
            + " h.utilisateur_id = ? AND s.date_suivi = ?",
        userId,
        date);
  }

  @Override
  public List<SuiviHabitude> findByUserBetweenDates(int userId, LocalDate start, LocalDate end) {
    return query(
        "SELECT s.* FROM suivi_habitude s JOIN habitude h ON h.id = s.habitude_id WHERE"
            + " h.utilisateur_id = ? AND s.date_suivi BETWEEN ? AND ? ORDER BY s.date_suivi",
        userId,
        start,
        end);
  }
}
