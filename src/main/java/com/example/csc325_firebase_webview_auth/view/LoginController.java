package com.example.csc325_firebase_webview_auth.view;

import com.google.firebase.auth.UserRecord;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Requirement 2: Sign-in form.
 *
 * The Firebase ADMIN SDK cannot verify a password by itself, so sign-in is
 * done through the Firebase Auth REST API (Identity Toolkit). Paste your
 * project's Web API key below - Firebase Console > Project Settings >
 * General > "Web API Key".
 *
 * If the key is left as the placeholder, the app falls back to only checking
 * that the account exists (fauth.getUserByEmail) so you can still demo it.
 */
public class LoginController {

    /** TODO: paste your Firebase Web API key here. */
    private static final String WEB_API_KEY = "PASTE_YOUR_WEB_API_KEY_HERE";

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    @FXML
    private void handleSignIn(ActionEvent event) {
        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter both email and password.");
            return;
        }

        errorLabel.setText("Signing in...");

        // Network call off the JavaFX thread so the UI stays responsive.
        Task<Boolean> signInTask = new Task<>() {
            @Override
            protected Boolean call() {
                return authenticate(email, password);
            }
        };
        signInTask.setOnSucceeded(e -> {
            if (signInTask.getValue()) {
                App.currentUserEmail = email;
                Platform.runLater(() -> {
                    try {
                        App.setRoot("/files/AccessFBView.fxml");
                    } catch (IOException ex) {
                        ex.printStackTrace();
                    }
                });
            } else {
                errorLabel.setText("Sign-in failed: wrong email or password.");
            }
        });
        new Thread(signInTask).start();
    }

    /** Verifies the email/password against Firebase Authentication. */
    private boolean authenticate(String email, String password) {
        if (WEB_API_KEY.startsWith("PASTE_")) {
            // Fallback: Admin SDK existence check only (no password verification).
            try {
                UserRecord user = App.fauth.getUserByEmail(email);
                System.out.println("Fallback sign-in for " + user.getEmail()
                        + " (add your Web API key for real password checks)");
                return user != null;
            } catch (Exception ex) {
                return false;
            }
        }
        try {
            String body = "{\"email\":\"" + email + "\",\"password\":\"" + password
                    + "\",\"returnSecureToken\":true}";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key="
                            + WEB_API_KEY))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200 && response.body().contains("\"idToken\"");
        } catch (Exception ex) {
            ex.printStackTrace();
            return false;
        }
    }

    @FXML
    private void goToRegister(ActionEvent event) throws IOException {
        App.setRoot("/files/RegisterView.fxml");
    }
}
