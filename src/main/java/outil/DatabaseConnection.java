package outil;

import exception.DataAccessException;
import java.io.*;
import java.sql.*;
import java.util.Properties;

public class DatabaseConnection {
  private final String url;
  private final String username;
  private final String password;

  public DatabaseConnection() {
    Properties properties = new Properties();
    String path = System.getProperty("db.config");

    try (InputStream stream =
        path == null
            ? DatabaseConnection.class.getResourceAsStream("/bd.properties")
            : new FileInputStream(path)) {
      if (stream == null) throw new IOException("Configuration file not found.");
      properties.load(new InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8));
      url = properties.getProperty("db.url");
      username = properties.getProperty("db.username");
      password = properties.getProperty("db.password");
      if (url == null || username == null || password == null)
        throw new IOException("Incomplete database configuration.");
    } catch (IOException cause) {
      throw new DataAccessException("Unable to read the database configuration.", cause);
    }
  }

  public DatabaseConnection(String url, String username, String password) {
    this.url = url;
    this.username = username;
    this.password = password;
  }

  public Connection open() throws SQLException {
    return DriverManager.getConnection(url, username, password);
  }
}
