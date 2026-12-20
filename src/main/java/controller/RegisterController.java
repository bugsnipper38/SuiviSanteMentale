package controller;

import application.MentalHealthApplication;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import outil.AppLogger;
import session.Session;
import ui.Async;

public class RegisterController {
  @FXML private VBox form;
  @FXML private TextField nameField, emailField;
  @FXML private PasswordField passwordField;
  @FXML private Label nameError, emailError, passwordError, formError, successLabel;
  @FXML private ProgressIndicator loading;

  @FXML
  private void createAccount() {
    String name = nameField.getText(),
        email = emailField.getText(),
        password = passwordField.getText();
    Async.message(nameError, name.isBlank() ? "Indiquez votre nom." : "");
    Async.message(emailError, email.isBlank() ? "Indiquez votre courriel." : "");
    Async.message(passwordError, password.isBlank() ? "Indiquez un mot de passe." : "");
    Async.message(successLabel, "");
    if (name.isBlank() || email.isBlank() || password.isBlank()) return;
    passwordField.clear();
    Async.run(
        form,
        loading,
        formError,
        () -> Session.getInstance().users().create(name, email, password),
        user -> {
          AppLogger.info(RegisterController.class, "Account created email=" + user.getEmail());
          Async.message(successLabel, "Compte créé. Vous pouvez vous connecter.");
        });
  }

  @FXML
  private void login() {
    MentalHealthApplication.show("login");
  }
}
