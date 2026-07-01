package com.example.csc325_firebase_webview_auth.view;

import com.example.csc325_firebase_webview_auth.model.Person;
import com.example.csc325_firebase_webview_auth.viewmodel.AccessDataViewModel;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.QuerySnapshot;
import com.google.cloud.firestore.WriteResult;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.Bucket;
import com.google.firebase.cloud.StorageClient;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.stage.FileChooser;

/**
 * Main view. Completed for the assignment:
 *  - Req 4: full menu implementation (File / Edit / Theme / Help)
 *  - Req 5: Firestore reads go into the TableView instead of a TextArea
 *  - Req 6: profile picture upload to Firebase Storage
 */
public class AccessFBView {

    @FXML private BorderPane rootPane;
    @FXML private TextField nameField;
    @FXML private TextField majorField;
    @FXML private TextField ageField;
    @FXML private Button writeButton;
    @FXML private Button readButton;
    @FXML private Label statusLabel;
    @FXML private ImageView profileImage;

    // Requirement 5: output goes to the TableView
    @FXML private TableView<Person> personTable;
    @FXML private TableColumn<Person, String> nameCol;
    @FXML private TableColumn<Person, String> majorCol;
    @FXML private TableColumn<Person, Integer> ageCol;

    private final ObservableList<Person> listOfUsers = FXCollections.observableArrayList();

    public ObservableList<Person> getListOfUsers() {
        return listOfUsers;
    }

    @FXML
    public void initialize() {
        // Bind columns to the Person model (getName / getMajor / getAge).
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        majorCol.setCellValueFactory(new PropertyValueFactory<>("major"));
        ageCol.setCellValueFactory(new PropertyValueFactory<>("age"));
        personTable.setItems(listOfUsers);
        personTable.setPlaceholder(new Label("No records - press Read to load from Firestore."));

        // Clicking a row loads it into the form (like the previous assignment).
        personTable.getSelectionModel().selectedItemProperty().addListener((obs, old, sel) -> {
            if (sel != null) {
                nameField.setText(sel.getName());
                majorField.setText(sel.getMajor());
                ageField.setText(String.valueOf(sel.getAge()));
            }
        });

        // Write is only enabled when name + major are filled in (MVVM binding).
        AccessDataViewModel accessDataViewModel = new AccessDataViewModel();
        nameField.textProperty().bindBidirectional(accessDataViewModel.userNameProperty());
        majorField.textProperty().bindBidirectional(accessDataViewModel.userMajorProperty());
        writeButton.disableProperty().bind(accessDataViewModel.isWritePossibleProperty().not());

        if (App.currentUserEmail != null) {
            statusLabel.setText("Signed in as " + App.currentUserEmail);
        }
    }

    /* ================================ Firestore ================================ */

    @FXML
    private void addRecord(ActionEvent event) {
        addData();
    }

    @FXML
    private void readRecord(ActionEvent event) {
        readFirebase();
    }

    public void addData() {
        int age;
        try {
            age = Integer.parseInt(ageField.getText().trim());
        } catch (Exception ex) {
            statusLabel.setText("Age must be a whole number.");
            return;
        }

        DocumentReference docRef = App.fstore.collection("References")
                .document(UUID.randomUUID().toString());

        Map<String, Object> data = new HashMap<>();
        data.put("Name", nameField.getText());
        data.put("Major", majorField.getText());
        data.put("Age", age);
        // asynchronously write data
        ApiFuture<WriteResult> result = docRef.set(data);
        statusLabel.setText("Record written for " + nameField.getText());
    }

    /** Requirement 5: read all documents and show them in the TableView. */
    public boolean readFirebase() {
        boolean key = false;
        listOfUsers.clear();

        ApiFuture<QuerySnapshot> future = App.fstore.collection("References").get();
        List<QueryDocumentSnapshot> documents;
        try {
            documents = future.get().getDocuments();
            if (!documents.isEmpty()) {
                for (QueryDocumentSnapshot document : documents) {
                    Person person = new Person(
                            document.getId(),
                            String.valueOf(document.getData().get("Name")),
                            String.valueOf(document.getData().get("Major")),
                            Integer.parseInt(document.getData().get("Age").toString()));
                    listOfUsers.add(person);
                }
                statusLabel.setText("Loaded " + documents.size() + " record(s) from Firestore.");
            } else {
                statusLabel.setText("No data found in Firestore.");
            }
            key = true;
        } catch (InterruptedException | ExecutionException ex) {
            ex.printStackTrace();
            statusLabel.setText("Error reading from Firestore.");
        }
        return key;
    }

    /* ======================= Requirement 6: Storage upload ======================= */

    @FXML
    private void uploadPicture(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a profile picture");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = chooser.showOpenDialog(rootPane.getScene().getWindow());
        if (file == null) {
            return;
        }
        statusLabel.setText("Uploading " + file.getName() + "...");

        // Upload off the UI thread.
        new Thread(() -> {
            try {
                Bucket bucket = StorageClient.getInstance().bucket();
                String contentType = Files.probeContentType(file.toPath());
                String objectName = "profile_images/" + file.getName();
                Blob blob = bucket.create(objectName,
                        Files.readAllBytes(file.toPath()),
                        contentType == null ? "image/png" : contentType);
                Platform.runLater(() -> {
                    profileImage.setImage(new Image(file.toURI().toString()));
                    statusLabel.setText("Uploaded to Firebase Storage: " + blob.getName());
                });
            } catch (Exception ex) {
                ex.printStackTrace();
                Platform.runLater(() ->
                        statusLabel.setText("Upload failed: " + ex.getMessage()));
            }
        }).start();
    }

    /* ==================== Requirement 4: menu implementation ==================== */

    @FXML
    private void menuRegister(ActionEvent event) throws IOException {
        App.setRoot("/files/RegisterView.fxml");
    }

    @FXML
    private void menuSignOut(ActionEvent event) throws IOException {
        App.currentUserEmail = null;
        App.setRoot("/files/LoginView.fxml");
    }

    @FXML
    private void menuClose(ActionEvent event) {
        Platform.exit();
    }

    @FXML
    private void menuDeleteSelected(ActionEvent event) {
        Person selected = personTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Select a row to delete first.");
            return;
        }
        if (selected.getDocId() != null) {
            App.fstore.collection("References").document(selected.getDocId()).delete();
        }
        listOfUsers.remove(selected);
        statusLabel.setText("Deleted " + selected.getName() + " from Firestore.");
    }

    @FXML
    private void menuClearForm(ActionEvent event) {
        nameField.clear();
        majorField.clear();
        ageField.clear();
        personTable.getSelectionModel().clearSelection();
        statusLabel.setText("Form cleared.");
    }

    @FXML
    private void menuLightTheme(ActionEvent event) {
        rootPane.getStyleClass().remove("dark");
    }

    @FXML
    private void menuDarkTheme(ActionEvent event) {
        if (!rootPane.getStyleClass().contains("dark")) {
            rootPane.getStyleClass().add("dark");
        }
    }

    @FXML
    private void menuAbout(ActionEvent event) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("About");
        alert.setHeaderText("FSC CSC325 - Firebase WebView Auth");
        alert.setContentText("JavaFX app connected to Firebase: Auth sign-in/registration, "
                + "Firestore records in a TableView, and profile picture uploads "
                + "to Firebase Storage.");
        alert.showAndWait();
    }

    /* ================================ Navigation ================================ */

    @FXML
    private void switchToSecondary() throws IOException {
        App.setRoot("/files/WebContainer.fxml");
    }
}
