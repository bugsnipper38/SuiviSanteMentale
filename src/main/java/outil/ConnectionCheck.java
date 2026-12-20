package outil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class ConnectionCheck {

  public static void main(String[] arguments) {

    try (Connection connection = new DatabaseConnection().open();
        PreparedStatement statement = connection.prepareStatement("SELECT DATABASE()");
        ResultSet result = statement.executeQuery()) {
      if (result.next()) {
        String base = result.getString(1);
        if (base == null) {
          System.out.println("MySQL connection successful, but no database is selected.");
        } else {
          System.out.println("MySQL connection successful!");
          System.out.println("Selected database: " + base);
        }
      } else {
        System.err.println("The connection check returned no result.");
      }
    } catch (Exception cause) {

      System.err.println("Database connection failed.");
      System.err.println("Check bd.properties: URL, port, database name, username and password.");
      System.err.println("Also check that the MySQL server is running.");
    }
  }
}
