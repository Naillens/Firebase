package com.example.csc325_firebase_webview_auth.model;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Initializes the connection to Firebase (Firestore + Storage).
 * Expects the service-account key at src/main/resources/files/key.json.
 *
 * @author MoaathAlrajab (starter) / completed for CSC325
 */
public class FirestoreContext {

    /** Firebase Storage bucket name, derived from the project id in key.json. */
    public static String storageBucket;

    public Firestore firebase() {
        try {
            InputStream keyStream = getClass().getResourceAsStream("/files/key.json");
            if (keyStream == null) {
                throw new IOException("key.json not found in src/main/resources/files/. "
                        + "Download it from Firebase Console > Project Settings > Service Accounts.");
            }
            // Read the key once so we can both build credentials and pull out the project id.
            byte[] keyBytes = keyStream.readAllBytes();
            String keyJson = new String(keyBytes, StandardCharsets.UTF_8);

            Matcher m = Pattern.compile("\"project_id\"\\s*:\\s*\"([^\"]+)\"").matcher(keyJson);
            String projectId = m.find() ? m.group(1) : "";

            // New Firebase projects (Oct 2024+) use <project-id>.firebasestorage.app.
            // Older projects use <project-id>.appspot.com - change the suffix if uploads fail.
            storageBucket = projectId + ".firebasestorage.app";

            FirebaseOptions options = new FirebaseOptions.Builder()
                    .setCredentials(GoogleCredentials.fromStream(new ByteArrayInputStream(keyBytes)))
                    .setStorageBucket(storageBucket)
                    .build();
            FirebaseApp.initializeApp(options);
            System.out.println("Firebase is initialized (project: " + projectId + ")");
        } catch (IOException ex) {
            ex.printStackTrace();
        }
        return FirestoreClient.getFirestore();
    }
}
