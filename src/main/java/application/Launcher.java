package application;

import javafx.application.Application;

public final class Launcher {

  private Launcher() {}

  public static void main(String[] arguments) {
    try {
      Application.launch(MentalHealthApplication.class, arguments);
    } catch (RuntimeException cause) {
      System.err.println("Unable to start JavaFX. Check the JDK and project dependencies.");

      throw cause;
    }
  }
}
