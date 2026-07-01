package com.example.csc325_firebase_webview_auth.view;

import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;

/**
 * Requirement 2: Registration form.
 * Creates the account in Firebase Authentication with the Admin SDK.
 */
public class RegisterController {

    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    @FXML private Label statusLabel;

    @FXML
    private void handleRegister(ActionEvent event) {
        String name = safe(nameField.getText());
        String email = safe(emailField.getText());
        String phone = safe(phoneField.getText());
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        String confirm = confirmField.getText() == null ? "" : confirmField.getText();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Name, email and password are required.");
            return;
        }
        if (password.length() < 6) {
            statusLabel.setText("Password must be at least 6 characters.");
            return;
        }
        if (!password.equals(confirm)) {
            statusLabel.setText("Passwords do not match.");
            return;
        }

        UserRecord.CreateRequest request = new UserRecord.CreateRequest()
                .setEmail(email)
                .setEmailVerified(false)
                .setPassword(password)
                .setDisplayName(name)
                .setDisabled(false);
        // Phone numbers must be in E.164 format (e.g. +16315551234) - only set if valid.
        if (phone.startsWith("+") && phone.length() >= 8) {
            request.setPhoneNumber(phone);
        }

        try {
            UserRecord userRecord = App.fauth.createUser(request);
            System.out.println("Successfully created new user: " + userRecord.getUid());
            App.currentUserEmail = email;
            statusLabel.setText("Account created! Redirecting...");
            App.setRoot("/files/AccessFBView.fxml");
        } catch (FirebaseAuthException ex) {
            statusLabel.setText("Registration failed: " + ex.getMessage());
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    @FXML
    private void goToLogin(ActionEvent event) throws IOException {
        App.setRoot("/files/LoginView.fxml");
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
