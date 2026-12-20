package controller;

import application.MentalHealthApplication;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import outil.AppLogger;
import session.Session;
import ui.Async;

public class LoginController {
  @FXML private VBox form;
  @FXML private TextField emailField;
  @FXML private PasswordField passwordField;
  @FXML private Label emailError, passwordError, formError;
  @FXML private ProgressIndicator loading;

  @FXML
  private void login() {
    String email = emailField.getText(), password = passwordField.getText();
    Async.message(emailError, email.isBlank() ? "Indiquez votre courriel." : "");
    Async.message(passwordError, password.isBlank() ? "Indiquez votre mot de passe." : "");
    if (email.isBlank() || password.isBlank()) return;
    passwordField.clear();
    Async.run(
        form,
        loading,
        formError,
        () -> Session.getInstance().users().authenticate(email, password),
        user -> {
          AppLogger.info(LoginController.class, "Login succeeded email=" + user.getEmail());
          Session.getInstance().open(user);
          MentalHealthApplication.show("main");
        },
        error -> AppLogger.warning(LoginController.class, "Login failed email=" + email, error));
  }

  @FXML
  private void register() {
    MentalHealthApplication.show("register");
  }
}
