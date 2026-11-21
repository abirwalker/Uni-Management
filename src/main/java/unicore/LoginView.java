package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class LoginView {

    private StackPane root;
    private ToggleGroup roleGroup;
    private Label idLabel;
    private Label idHint;
    private Label idError;
    private Label pwError;
    private TextField idField;
    private PasswordField pwField;
    private Button signInButton;

    public LoginView() {
        VBox intro = makeIntro();
        VBox card = makeCard();

        HBox content = new HBox(48, intro, card);
        content.setAlignment(Pos.CENTER);
        content.setFillHeight(false);
        content.setMaxWidth(1040);
        content.setPadding(new Insets(40, 24, 40, 24));
        HBox.setHgrow(intro, Priority.ALWAYS);

        root = new StackPane(content);
        root.getStyleClass().add("wash");

        updateRoleText();
    }

    public Parent getRoot() {
        return root;
    }

    private VBox makeIntro() {
        Label uni = new Label("Uni");
        uni.getStyleClass().add("brand-title");
        Label core = new Label("Core");
        core.getStyleClass().addAll("brand-title", "brand-core");

        Label tagline = new Label("University portal");
        tagline.getStyleClass().add("intro-text");
        HBox.setMargin(tagline, new Insets(0, 0, 0, 16));

        HBox brand = new HBox(uni, core, tagline);
        brand.setAlignment(Pos.BASELINE_LEFT);
        return new VBox(brand);
    }

    private VBox makeCard() {
        Label heading = new Label("Sign in");
        heading.getStyleClass().add("card-title");

        roleGroup = new ToggleGroup();
        HBox roles = new HBox(
                roleButton("Student", "student", true),
                roleButton("Faculty", "faculty", false),
                roleButton("Office", "admin", false));
        roles.getStyleClass().add("seg");
        roleGroup.selectedToggleProperty().addListener((obs, oldRole, newRole) -> {
            if (newRole == null) {
                roleGroup.selectToggle(oldRole);
            } else {
                updateRoleText();
            }
        });

        idLabel = new Label();
        idLabel.getStyleClass().add("field-label");
        idField = new TextField();
        idHint = new Label();
        idHint.getStyleClass().add("hint");
        idError = new Label();
        idError.getStyleClass().add("error-msg");
        VBox idBox = new VBox(6, idLabel, idField, idHint, idError);

        Label pwLabel = new Label("Password");
        pwLabel.getStyleClass().add("field-label");
        pwField = new PasswordField();
        Hyperlink pwHelp = new Hyperlink("Forgot your password?");
        pwHelp.getStyleClass().add("link");
        pwHelp.setOnAction(e -> {
            showForgotPassword();
            pwHelp.setVisited(false);
        });
        pwError = new Label();
        pwError.getStyleClass().add("error-msg");
        VBox pwBox = new VBox(6, pwLabel, pwField, pwHelp, pwError);

        signInButton = new Button();
        signInButton.getStyleClass().add("btn");
        signInButton.setMaxWidth(Double.MAX_VALUE);
        signInButton.setDefaultButton(true);
        signInButton.setOnAction(e -> signIn());

        VBox card = new VBox(18, heading, roles, idBox, pwBox, signInButton);
        card.getStyleClass().add("login-card");
        card.setPrefWidth(440);
        card.setMinWidth(380);
        return card;
    }

    private ToggleButton roleButton(String text, String role, boolean selected) {
        ToggleButton button = new ToggleButton(text);
        button.setToggleGroup(roleGroup);
        button.setSelected(selected);
        button.setUserData(role);
        button.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(button, Priority.ALWAYS);
        return button;
    }

    private String getRole() {
        return (String) roleGroup.getSelectedToggle().getUserData();
    }

    private void updateRoleText() {
        String role = getRole();
        if (role.equals("student")) {
            idLabel.setText("Student ID");
            idHint.setText("Enter your 11-digit student ID");
            signInButton.setText("Sign in as student");
        } else if (role.equals("faculty")) {
            idLabel.setText("Faculty Email");
            idHint.setText("Enter your faculty email");
            signInButton.setText("Sign in as faculty");
        } else {
            idLabel.setText("Office Username");
            idHint.setText("Enter your office username");
            signInButton.setText("Sign in as office staff");
        }
        clearErrors();
    }

    private void signIn() {
        clearErrors();
        String id = idField.getText().trim();
        String password = pwField.getText();
        boolean idOk = true;

        if (id.isEmpty()) {
            showError(idField, idError, "Enter your " + idLabel.getText().toLowerCase() + ".");
            idOk = false;
        } else if (getRole().equals("student") && !id.matches("\\d{11}")) {
            showError(idField, idError, "A student ID has exactly 11 digits.");
            idOk = false;
        }
        if (password.isEmpty()) {
            showError(pwField, pwError, "Enter your password.");
        }

        if (!idOk) {
            idField.requestFocus();
        } else if (password.isEmpty()) {
            pwField.requestFocus();
        } else {
            checkLogin(id, password);
        }
    }

    private void checkLogin(String id, String password) {
        String sql = "SELECT user_id, student_id, faculty_id FROM users WHERE username = ? AND password = SHA2(?, 256) AND role = ?";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.setString(2, password);
            ps.setString(3, getRole());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                if (getRole().equals("student")) {
                    StudentDashboard dashboard = new StudentDashboard(rs.getString("student_id"));
                    root.getScene().setRoot(dashboard.getRoot());
                } else if (getRole().equals("faculty")) {
                    FacultyDashboard dashboard = new FacultyDashboard(rs.getInt("faculty_id"));
                    root.getScene().setRoot(dashboard.getRoot());
                } else {
                    OfficeDashboard dashboard = new OfficeDashboard(id);
                    root.getScene().setRoot(dashboard.getRoot());
                }
            } else {
                idField.getStyleClass().add("invalid");
                showError(pwField, pwError, "Wrong " + idLabel.getText().toLowerCase() + " or password.");
                pwField.clear();
                pwField.requestFocus();
            }
        } catch (SQLException e) {
            pwError.setText("Could not connect to the database.");
            System.out.println(e.getMessage());
        }
    }

    private void showForgotPassword() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.initOwner(root.getScene().getWindow());
        alert.setTitle("Forgot password");
        alert.setHeaderText("Contact the registrar's office");
        alert.setContentText("Passwords can only be reset by the registrar's office. "
                + "Bring your ID card to the office and they will set a new password for you.");
        alert.showAndWait();
    }

    private void showError(TextField field, Label errorLabel, String message) {
        field.getStyleClass().add("invalid");
        errorLabel.setText(message);
    }

    private void clearErrors() {
        idField.getStyleClass().remove("invalid");
        pwField.getStyleClass().remove("invalid");
        idError.setText("");
        pwError.setText("");
    }
}
