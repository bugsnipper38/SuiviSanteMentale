package service;

import dao.*;
import exception.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import modele.*;
import outil.PasswordUtil;

public class UtilisateurService {
  private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
  private final UtilisateurDao users;

  public UtilisateurService(UtilisateurDao users) {
    this.users = Objects.requireNonNull(users);
  }

  private String normalizeEmail(String email) {
    String normalized = Validation.text(email, 254, "Email").toLowerCase(Locale.ROOT);

    Validation.require(
        EMAIL_PATTERN.matcher(normalized).matches(), "The email address is invalid.");
    return normalized;
  }

  private void validatePassword(String password) {

    Validation.require(
        password != null && password.codePointCount(0, password.length()) >= 8,
        "The password must contain at least 8 characters.");
    Validation.require(
        password.getBytes(StandardCharsets.UTF_8).length <= 72,
        "The password must not exceed 72 UTF-8 bytes.");
  }

  public Utilisateur create(String name, String email, String password) {
    String validName = Validation.text(name, 100, "Name"), normalizedEmail = normalizeEmail(email);
    validatePassword(password);

    if (users.findByEmail(normalizedEmail).isPresent())
      throw new DuplicateException("This email address is already in use.");

    Utilisateur account = new Utilisateur(null, validName, normalizedEmail, PasswordUtil.hash(password));
    try {
      return users.create(account);
    } catch (DataAccessException cause) {
      throw Validation.translateDuplicate(cause, "This email address is already in use.");
    }
  }

  public Utilisateur authenticate(String email, String password) {
    String normalizedEmail = normalizeEmail(email);

    validatePassword(password);
    Utilisateur account = users.findByEmail(normalizedEmail).orElse(null);

    if (account == null || !PasswordUtil.verify(password, account.getPasswordHash()))
      throw new ValidationException("Incorrect email address or password.");
    return account;
  }

  public Utilisateur getById(int currentUserId) {

    Validation.require(currentUserId > 0, "An authenticated user session is required.");
    return users
        .findById(currentUserId)
        .orElseThrow(() -> new DataNotFoundException("User account not found."));
  }

  public Utilisateur updateProfile(int currentUserId, String name, String email) {
    Utilisateur account = getById(currentUserId);
    String normalizedEmail = normalizeEmail(email);
    Optional<Utilisateur> existing = users.findByEmail(normalizedEmail);

    if (existing.isPresent() && !Objects.equals(existing.get().getId(), account.getId()))
      throw new DuplicateException("This email address is already in use.");
    account.setName(Validation.text(name, 100, "Name"));
    account.setEmail(normalizedEmail);
    try {
      if (!users.update(account)) throw new DataNotFoundException("User account not found.");
    } catch (DataAccessException cause) {
      throw Validation.translateDuplicate(cause, "This email address is already in use.");
    }
    return account;
  }

  public void changePassword(int currentUserId, String oldPassword, String newPassword) {
    Utilisateur account = getById(currentUserId);
    validatePassword(oldPassword);

    Validation.require(
        PasswordUtil.verify(oldPassword, account.getPasswordHash()),
        "The current password is incorrect.");
    validatePassword(newPassword);
    account.setPasswordHash(PasswordUtil.hash(newPassword));
    if (!users.update(account)) throw new DataNotFoundException("User account not found.");
  }

  public void deleteAccount(int currentUserId, String password) {
    Utilisateur account = getById(currentUserId);
    validatePassword(password);

    Validation.require(
        PasswordUtil.verify(password, account.getPasswordHash()),
        "The current password is incorrect.");
    if (!users.delete(account.getId())) throw new DataNotFoundException("User account not found.");
  }
}
