package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class StudentListPage {

    private static final double[] COLS = {120, -1, 150, 110, 80};

    private VBox root = new VBox(16);
    private VBox rows = new VBox();
    private Label countLabel = Ui.label("", "hint");
    private TextField search = new TextField();
    private Label message = new Label();
    private boolean adding;

    public StudentListPage() {
        search.setPromptText("Search ID or name");
        search.setPrefWidth(260);
        search.textProperty().addListener((obs, oldText, newText) -> loadStudents());
        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);
        build();
    }

    public VBox getRoot() {
        return root;
    }

    private void build() {
        root.getChildren().clear();
        if (!message.getText().isEmpty()) {
            root.getChildren().add(message);
        }

        GridPane cards = new GridPane();
        cards.setHgap(16);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(100.0 / 3);
            cards.getColumnConstraints().add(col);
        }
        cards.add(statCard("Students", count("SELECT COUNT(*) FROM students"), "on record"), 0, 0);
        cards.add(statCard("Active", count("SELECT COUNT(*) FROM students WHERE status = 'Active'"), "currently studying"), 1, 0);
        cards.add(statCard("Programs", count("SELECT COUNT(*) FROM programs"), "offered"), 2, 0);
        root.getChildren().add(cards);

        if (adding) {
            root.getChildren().add(makeForm());
        }

        Button add = new Button("Add student");
        add.getStyleClass().add("btn-small");
        add.setOnAction(e -> {
            adding = true;
            message.setText("");
            build();
        });
        HBox tools = new HBox(10, search, add);
        tools.setAlignment(Pos.CENTER_RIGHT);

        VBox list = Ui.panel(Ui.panelHead("All students", tools),
                Ui.headRow(COLS, new String[] {"ID", "Name", "Program", "Intake", "Status"},
                        new boolean[] {false, false, false, false, false}),
                rows, countLabel);
        root.getChildren().add(list);
        loadStudents();
    }

    private String count(String sql) {
        try (Connection con = Database.connect();
             ResultSet rs = con.createStatement().executeQuery(sql)) {
            if (rs.next()) {
                return rs.getString(1);
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return "-";
    }

    private VBox statCard(String key, String value, String note) {
        VBox card = new VBox(4, Ui.label(key, "panel-title"), Ui.label(value, "stat-value"), Ui.label(note, "hint"));
        card.getStyleClass().add("panel");
        return card;
    }

    private void loadStudents() {
        rows.getChildren().clear();
        String find = "%" + search.getText().trim() + "%";
        String sql = "SELECT s.student_id, s.full_name, p.program_code, s.intake, s.section, s.status "
                + "FROM students s JOIN programs p ON s.program_id = p.program_id "
                + "WHERE s.student_id LIKE ? OR s.full_name LIKE ? "
                + "ORDER BY s.student_id";
        int found = 0;
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, find);
            ps.setString(2, find);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String status = rs.getString("status");
                rows.getChildren().add(Ui.row(COLS,
                        Ui.label(rs.getString("student_id"), "card-id"),
                        Ui.label(rs.getString("full_name"), "info-value"),
                        Ui.label(rs.getString("program_code"), "slot"),
                        Ui.label(rs.getInt("intake") + ", Sec " + rs.getInt("section"), "slot"),
                        new HBox(Ui.label(status, status.equals("Active") ? "status-tag" : "warn-tag"))));
                found++;
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        countLabel.setText(found == 0 ? "No students match." : found + (found == 1 ? " student" : " students"));
    }

    private VBox makeForm() {
        TextField idField = new TextField();
        idField.setPromptText("11 digits");
        TextField nameField = new TextField();
        TextField intakeField = new TextField();
        TextField sectionField = new TextField();
        TextField dateField = new TextField(LocalDate.now().toString());
        dateField.setPromptText("yyyy-mm-dd");
        TextField emailField = new TextField();
        emailField.setPromptText("Optional");
        TextField phoneField = new TextField();
        phoneField.setPromptText("Optional");
        TextField passwordField = new TextField();
        passwordField.setPromptText("Student changes it later");

        ArrayList<Integer> programIds = new ArrayList<>();
        ComboBox<String> programBox = new ComboBox<>();
        try (Connection con = Database.connect();
             ResultSet rs = con.createStatement()
                     .executeQuery("SELECT program_id, program_name FROM programs ORDER BY program_name")) {
            while (rs.next()) {
                programIds.add(rs.getInt("program_id"));
                programBox.getItems().add(rs.getString("program_name"));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        if (!programIds.isEmpty()) {
            programBox.getSelectionModel().select(0);
        }

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(12);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(100.0 / 3);
            form.getColumnConstraints().add(col);
        }
        form.add(Ui.field("Student ID", idField), 0, 0);
        form.add(Ui.field("Full name", nameField), 1, 0);
        form.add(Ui.field("Program", programBox), 2, 0);
        form.add(Ui.field("Intake", intakeField), 0, 1);
        form.add(Ui.field("Section", sectionField), 1, 1);
        form.add(Ui.field("Admitted on", dateField), 2, 1);
        form.add(Ui.field("Email", emailField), 0, 2);
        form.add(Ui.field("Phone", phoneField), 1, 2);
        form.add(Ui.field("First password", passwordField), 2, 2);

        Label error = Ui.label("", "error-msg");
        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("btn-ghost");
        cancel.setOnAction(e -> {
            adding = false;
            build();
        });
        Button save = new Button("Save student");
        save.getStyleClass().add("btn");
        save.setOnAction(e -> {
            for (TextField f : new TextField[] {idField, nameField, intakeField, sectionField, dateField, passwordField}) {
                f.getStyleClass().remove("invalid");
            }
            String id = idField.getText().trim();
            String name = nameField.getText().trim();
            if (id.length() != 11 || !id.chars().allMatch(Character::isDigit)) {
                showError(idField, error, "Student ID must be 11 digits.");
                return;
            }
            if (name.isEmpty()) {
                showError(nameField, error, "Enter the full name.");
                return;
            }
            int intake = toNumber(intakeField.getText());
            if (intake <= 0) {
                showError(intakeField, error, "Intake must be a number.");
                return;
            }
            int section = toNumber(sectionField.getText());
            if (section <= 0) {
                showError(sectionField, error, "Section must be a number.");
                return;
            }
            LocalDate admitted;
            try {
                admitted = LocalDate.parse(dateField.getText().trim());
            } catch (DateTimeParseException ex) {
                showError(dateField, error, "Use the date format yyyy-mm-dd.");
                return;
            }
            if (passwordField.getText().length() < 4) {
                showError(passwordField, error, "Password needs at least 4 characters.");
                return;
            }
            int program = programIds.get(programBox.getSelectionModel().getSelectedIndex());
            saveStudent(id, name, program, intake, section, admitted, emailField.getText().trim(),
                    phoneField.getText().trim(), passwordField.getText(), error);
        });

        HBox buttons = new HBox(10, error, Ui.spacer(), cancel, save);
        buttons.setAlignment(Pos.CENTER_LEFT);
        return Ui.panel(Ui.label("New student", "panel-title"), form, buttons);
    }

    private int toNumber(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void showError(TextField field, Label error, String text) {
        field.getStyleClass().add("invalid");
        error.setText(text);
    }

    private void saveStudent(String id, String name, int program, int intake, int section, LocalDate admitted,
                             String email, String phone, String password, Label error) {
        Connection con = null;
        try {
            con = Database.connect();
            con.setAutoCommit(false);

            PreparedStatement student = con.prepareStatement(
                    "INSERT INTO students VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'Active')");
            student.setString(1, id);
            student.setString(2, name);
            student.setString(3, email.isEmpty() ? null : email);
            student.setString(4, phone.isEmpty() ? null : phone);
            student.setInt(5, program);
            student.setInt(6, intake);
            student.setInt(7, section);
            student.setDate(8, java.sql.Date.valueOf(admitted));
            student.executeUpdate();

            PreparedStatement user = con.prepareStatement(
                    "INSERT INTO users (username, password, role, student_id) VALUES (?, SHA2(?, 256), 'student', ?)");
            user.setString(1, id);
            user.setString(2, password);
            user.setString(3, id);
            user.executeUpdate();

            con.commit();
            adding = false;
            message.setText("Added " + name + " (" + id + "). They can sign in with their ID.");
            message.getStyleClass().setAll("label", "notice", "notice-ok");
            build();
        } catch (SQLException e) {
            try {
                if (con != null) {
                    con.rollback();
                }
            } catch (SQLException ex) {
                System.out.println(ex.getMessage());
            }
            if (e.getErrorCode() == 1062 && e.getMessage().contains("email")) {
                error.setText("That email is already used.");
            } else if (e.getErrorCode() == 1062) {
                error.setText("Student " + id + " already exists.");
            } else {
                error.setText(e.getMessage());
            }
        } finally {
            if (con != null) {
                try {
                    con.close();
                } catch (SQLException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }
}
