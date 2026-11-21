package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;

import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class MarkSheet {

    private static final double[] COLS = {120, -1, 90, 50, 64, 56};
    private static final double[] LOG_COLS = {130, 120, -1, 100, 170};
    private static final DateTimeFormatter WHEN =
            DateTimeFormatter.ofPattern("d MMM, h:mm a");

    private VBox root;
    private int sectionId;
    private String teacher;
    private VBox history = new VBox();
    private Label message = new Label();
    private VBox rows = new VBox();

    private ArrayList<Integer> assessmentIds = new ArrayList<>();
    private ArrayList<String> assessmentTitles = new ArrayList<>();
    private ArrayList<Double> assessmentMax = new ArrayList<>();
    private int selected;
    private boolean editing;
    private String publishedOn;
    private HBox picker = new HBox();
    private HBox footer = new HBox(10);

    private ArrayList<Integer> enrollmentIds = new ArrayList<>();
    private ArrayList<String> studentIds = new ArrayList<>();
    private ArrayList<String> studentNames = new ArrayList<>();
    private ArrayList<TextField> fields = new ArrayList<>();
    private HashMap<Integer, Double> savedMarks = new HashMap<>();

    public MarkSheet(int sectionId, String teacher) {
        this.sectionId = sectionId;
        this.teacher = teacher;
        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);
        message.setVisible(false);
        message.managedProperty().bind(message.visibleProperty());

        loadAssessments();
        loadStudents();
        loadPublished();

        root = new VBox(16);
        if (assessmentIds.isEmpty()) {
            root.getChildren().add(Ui.panel(Ui.label("No assessments yet", "info-value"),
                    Ui.label("Assessments for this section are set by the office.", "hint")));
            return;
        }
        if (studentIds.isEmpty()) {
            root.getChildren().add(Ui.panel(Ui.label("No students yet", "info-value"),
                    Ui.label("Students show here once they register for this section.", "hint")));
            return;
        }

        ToggleGroup group = new ToggleGroup();
        picker.getStyleClass().add("seg");
        for (int i = 0; i < assessmentIds.size(); i++) {
            ToggleButton button = new ToggleButton(assessmentTitles.get(i));
            button.setToggleGroup(group);
            button.setUserData(i);
            picker.getChildren().add(button);
        }
        group.selectedToggleProperty().addListener((obs, oldItem, newItem) -> {
            if (newItem == null) {
                group.selectToggle(oldItem);
            } else {
                selected = (Integer) newItem.getUserData();
                message.setVisible(false);
                editing = false;
                showMarks();
            }
        });

        footer.setAlignment(Pos.CENTER_RIGHT);

        VBox sheet = Ui.panel(Ui.panelHead("Marks sheet", picker),
                Ui.headRow(COLS, new String[] {"ID", "Name", "Marks", "", "Total", "Grade"},
                        new boolean[] {false, false, false, false, true, false}),
                rows, footer);
        root.getChildren().addAll(message, sheet, history);
        loadHistory();

        group.selectToggle(group.getToggles().get(0));
    }

    public VBox getRoot() {
        return root;
    }

    private void loadAssessments() {
        String sql = "SELECT assessment_id, title, max_marks FROM assessments "
                + "WHERE section_id = ? ORDER BY assessment_id";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                assessmentIds.add(rs.getInt("assessment_id"));
                assessmentTitles.add(rs.getString("title"));
                assessmentMax.add(rs.getDouble("max_marks"));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private void loadStudents() {
        String sql = "SELECT e.enrollment_id, s.student_id, s.full_name FROM enrollments e "
                + "JOIN students s ON e.student_id = s.student_id "
                + "WHERE e.section_id = ? ORDER BY s.student_id";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                enrollmentIds.add(rs.getInt("enrollment_id"));
                studentIds.add(rs.getString("student_id"));
                studentNames.add(rs.getString("full_name"));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private void setEditing(boolean value) {
        editing = value;
        message.setVisible(false);
        showMarks();
        if (editing && !fields.isEmpty()) {
            fields.get(0).requestFocus();
        }
    }

    private void showFooter() {
        footer.getChildren().clear();
        footer.getChildren().add(Ui.spacer());
        if (editing) {
            Button cancel = new Button("Cancel");
            cancel.getStyleClass().add("btn-ghost");
            cancel.setOnAction(e -> setEditing(false));
            Button save = new Button("Save marks");
            save.getStyleClass().add("btn");
            save.setOnAction(e -> saveMarks());
            footer.getChildren().addAll(cancel, save);
        } else if (publishedOn != null) {
            footer.getChildren().add(Ui.label("Published " + publishedOn + " · marks are locked", "status-tag"));
        } else {
            Button publish = new Button("Publish results");
            publish.getStyleClass().add("btn-ghost");
            publish.setOnAction(e -> publish());
            Button edit = new Button("Edit marks");
            edit.getStyleClass().add("btn");
            edit.setOnAction(e -> setEditing(true));
            footer.getChildren().addAll(publish, edit);
        }
        picker.setDisable(editing);
    }

    private void showMarks() {
        savedMarks.clear();
        HashMap<Integer, String> totals = new HashMap<>();
        HashMap<Integer, String> grades = new HashMap<>();

        try (Connection con = Database.connect()) {
            PreparedStatement ps = con.prepareStatement(
                    "SELECT enrollment_id, marks_obtained FROM grades WHERE assessment_id = ?");
            ps.setInt(1, assessmentIds.get(selected));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                savedMarks.put(rs.getInt("enrollment_id"), rs.getDouble("marks_obtained"));
            }

            PreparedStatement ps2 = con.prepareStatement(
                    "SELECT t.enrollment_id, t.total_marks, t.letter_grade FROM transcript_view t "
                    + "JOIN enrollments e ON t.enrollment_id = e.enrollment_id WHERE e.section_id = ?");
            ps2.setInt(1, sectionId);
            ResultSet rs2 = ps2.executeQuery();
            while (rs2.next()) {
                totals.put(rs2.getInt("enrollment_id"), formatMarks(rs2.getDouble("total_marks")));
                grades.put(rs2.getInt("enrollment_id"), rs2.getString("letter_grade"));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        rows.getChildren().clear();
        fields.clear();
        for (int i = 0; i < enrollmentIds.size(); i++) {
            int enrollmentId = enrollmentIds.get(i);
            String mark = savedMarks.containsKey(enrollmentId) ? formatMarks(savedMarks.get(enrollmentId)) : "";
            Region markCell;
            if (editing) {
                TextField field = new TextField(mark);
                field.getStyleClass().add("mark-field");
                fields.add(field);
                markCell = field;
            } else {
                markCell = Ui.label(mark.isEmpty() ? "-" : mark, "info-value", "mark-value");
            }

            Label grade = Ui.label(grades.getOrDefault(enrollmentId, "-"), "grade");
            if ("F".equals(grades.get(enrollmentId))) {
                grade.getStyleClass().add("danger-text");
            }
            rows.getChildren().add(Ui.row(COLS,
                    Ui.label(studentIds.get(i), "card-id"),
                    Ui.label(studentNames.get(i), "slot"),
                    markCell,
                    Ui.label("/ " + formatMarks(assessmentMax.get(selected)), "hint"),
                    Ui.number(totals.getOrDefault(enrollmentId, "-"), "slot"),
                    grade));
        }
        showFooter();
    }

    private void saveMarks() {
        for (TextField field : fields) {
            field.getStyleClass().remove("invalid");
        }

        double[] marks = new double[fields.size()];
        for (int i = 0; i < fields.size(); i++) {
            String text = fields.get(i).getText().trim();
            if (text.isEmpty()) {
                marks[i] = -1;
                continue;
            }
            try {
                marks[i] = Double.parseDouble(text);
            } catch (NumberFormatException e) {
                marks[i] = -2;
            }
            if (marks[i] < 0) {
                fields.get(i).getStyleClass().add("invalid");
                showMessage(studentIds.get(i) + ": marks must be a number from 0 up.", false);
                return;
            }
        }

        int assessmentId = assessmentIds.get(selected);
        int count = 0;
        Connection con = null;
        try {
            con = Database.connect();
            con.setAutoCommit(false);
            PreparedStatement who = con.prepareStatement("SET @changed_by = ?");
            who.setString(1, teacher);
            who.execute();
            PreparedStatement insert = con.prepareStatement(
                    "INSERT INTO grades (enrollment_id, assessment_id, marks_obtained) VALUES (?, ?, ?)");
            PreparedStatement update = con.prepareStatement(
                    "UPDATE grades SET marks_obtained = ? WHERE enrollment_id = ? AND assessment_id = ?");

            for (int i = 0; i < fields.size(); i++) {
                if (marks[i] < 0) {
                    continue;
                }
                int enrollmentId = enrollmentIds.get(i);
                try {
                    if (savedMarks.containsKey(enrollmentId)) {
                        update.setDouble(1, marks[i]);
                        update.setInt(2, enrollmentId);
                        update.setInt(3, assessmentId);
                        update.executeUpdate();
                    } else {
                        insert.setInt(1, enrollmentId);
                        insert.setInt(2, assessmentId);
                        insert.setDouble(3, marks[i]);
                        insert.executeUpdate();
                    }
                    count++;
                } catch (SQLException e) {
                    con.rollback();
                    fields.get(i).getStyleClass().add("invalid");
                    showMessage(studentIds.get(i) + ": " + e.getMessage() + ". Nothing was saved.", false);
                    return;
                }
            }
            con.commit();
            editing = false;
            showMessage("Saved " + assessmentTitles.get(selected) + " marks for " + count + (count == 1 ? " student." : " students."), true);
            showMarks();
            loadHistory();
        } catch (SQLException e) {
            showMessage("Could not save marks: " + e.getMessage(), false);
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

    private void loadPublished() {
        publishedOn = null;
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT published_at FROM published_sections WHERE section_id = ?")) {
            ps.setInt(1, sectionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                publishedOn = rs.getTimestamp("published_at").toLocalDateTime()
                        .format(DateTimeFormatter.ofPattern("d MMM yyyy"));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private void publish() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(root.getScene().getWindow());
        confirm.setTitle("Publish results");
        confirm.setHeaderText("Publish results for this section?");
        confirm.setContentText("Students will see their grades, and marks can no longer be changed.");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement("INSERT INTO published_sections (section_id) VALUES (?)")) {
            ps.setInt(1, sectionId);
            ps.executeUpdate();
            loadPublished();
            showMessage("Results published. Students can see their grades now.", true);
            showMarks();
        } catch (SQLException e) {
            showMessage("Could not publish: " + e.getMessage() + ".", false);
        }
    }

    private void loadHistory() {
        VBox list = new VBox();
        String sql = "SELECT l.changed_at, e.student_id, a.title, l.old_marks, l.new_marks, l.changed_by "
                + "FROM grade_log l "
                + "JOIN grades g ON l.grade_id = g.grade_id "
                + "JOIN enrollments e ON g.enrollment_id = e.enrollment_id "
                + "JOIN assessments a ON g.assessment_id = a.assessment_id "
                + "WHERE e.section_id = ? ORDER BY l.log_id DESC LIMIT 8";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, sectionId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.getChildren().add(Ui.row(LOG_COLS,
                        Ui.label(rs.getTimestamp("changed_at").toLocalDateTime().format(WHEN), "slot"),
                        Ui.label(rs.getString("student_id"), "card-id"),
                        Ui.label(rs.getString("title"), "slot"),
                        Ui.number(formatMarks(rs.getDouble("old_marks")) + "  →  "
                                + formatMarks(rs.getDouble("new_marks")), "info-value"),
                        Ui.label(rs.getString("changed_by"), "hint")));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        history.getChildren().clear();
        if (list.getChildren().isEmpty()) {
            return;
        }
        history.getChildren().add(Ui.panel(Ui.panelHead("Changed marks", Ui.label("Logged by the database", "hint")),
                Ui.headRow(LOG_COLS, new String[] {"When", "Student", "Assessment", "Old → new", "By"},
                        new boolean[] {false, false, false, true, false}),
                list));
    }

    private void showMessage(String text, boolean ok) {
        message.setText(text);
        message.getStyleClass().setAll("label", "notice", ok ? "notice-ok" : "notice-error");
        message.setVisible(true);
    }

    private String formatMarks(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.valueOf(value);
    }
}
