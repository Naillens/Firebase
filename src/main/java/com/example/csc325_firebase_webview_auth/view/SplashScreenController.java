package com.example.csc325_firebase_webview_auth.view;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;

/**
 * Requirement 1: Splash screen.
 * Fades the logo in, waits ~2.5 seconds, then moves to the sign-in form.
 */
public class SplashScreenController {

    @FXML
    private VBox splashBox;

    @FXML
    public void initialize() {
        FadeTransition fade = new FadeTransition(Duration.seconds(1.2), splashBox);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();

        PauseTransition wait = new PauseTransition(Duration.seconds(2.5));
        wait.setOnFinished(e -> {
            try {
                App.setRoot("/files/LoginView.fxml");
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        });
        wait.play();
    }
}
