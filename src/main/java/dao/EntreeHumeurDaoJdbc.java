package dao;

import exception.DataAccessException;
import java.sql.*;
import java.time.*;
import java.util.*;
import modele.EntreeHumeur;
import outil.DatabaseConnection;

public class EntreeHumeurDaoJdbc implements EntreeHumeurDao {
  private final DatabaseConnection connections;
  private static final String INSERT_SQL =
      "INSERT INTO entree_humeur (date_saisie, score, commentaire, utilisateur_id) VALUES (?, ?,"
          + " ?, ?)";
  private static final String FIND_BY_ID_SQL = "SELECT * FROM entree_humeur WHERE id = ?";
  private static final String FIND_ALL_SQL = "SELECT * FROM entree_humeur ORDER BY id";
  private static final String UPDATE_SQL =
      "UPDATE entree_humeur SET date_saisie = ?, score = ?, commentaire = ?, utilisateur_id = ?"
          + " WHERE id = ?";
  private static final String DELETE_SQL = "DELETE FROM entree_humeur WHERE id = ?";

  public EntreeHumeurDaoJdbc(DatabaseConnection connections) {
    this.connections = connections;
  }

  @Override
  public EntreeHumeur create(EntreeHumeur entity) {
    try (Connection connection = connections.open()) {
      return insert(connection, entity);
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to save data.", cause);
    }
  }

  @Override
  public Optional<EntreeHumeur> findById(int id) {
    return query(FIND_BY_ID_SQL, id).stream().findFirst();
  }

  @Override
  public List<EntreeHumeur> findAll() {
    return query(FIND_ALL_SQL);
  }

  @Override
  public boolean update(EntreeHumeur entity) {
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

  private EntreeHumeur insert(Connection connection, EntreeHumeur entity) throws SQLException {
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

  private void bindValues(PreparedStatement statement, EntreeHumeur entity) throws SQLException {
    statement.setObject(1, entity.getEntryDate());
    statement.setInt(2, entity.getScore());
    statement.setString(3, entity.getComment());
    statement.setObject(4, entity.getUserId());
  }

  private EntreeHumeur read(ResultSet result) throws SQLException {
    return new EntreeHumeur(
        result.getObject("id", Integer.class),
        result.getObject("date_saisie", LocalDate.class),
        result.getInt("score"),
        result.getString("commentaire"),
        result.getObject("utilisateur_id", Integer.class));
  }

  private void bind(PreparedStatement statement, Object... parameters) throws SQLException {
    for (int index = 0; index < parameters.length; index++)
      statement.setObject(index + 1, parameters[index]);
  }

  private List<EntreeHumeur> query(String sql, Object... parameters) {
    try (Connection connection = connections.open();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      bind(statement, parameters);
      try (ResultSet result = statement.executeQuery()) {
        List<EntreeHumeur> rows = new ArrayList<>();
        while (result.next()) rows.add(read(result));
        return rows;
      }
    } catch (SQLException cause) {
      throw new DataAccessException("Unable to retrieve data.", cause);
    }
  }

  @Override
  public Optional<EntreeHumeur> findByUserAndDate(int userId, LocalDate date) {
    return query(
            "SELECT * FROM entree_humeur WHERE utilisateur_id = ? AND date_saisie = ?",
            userId,
            date)
        .stream()
        .findFirst();
  }

  @Override
  public List<EntreeHumeur> findByUserBetweenDates(int userId, LocalDate start, LocalDate end) {
    return query(
        "SELECT * FROM entree_humeur WHERE utilisateur_id = ? AND date_saisie BETWEEN ? AND ? ORDER"
            + " BY date_saisie",
        userId,
        start,
        end);
  }
}
