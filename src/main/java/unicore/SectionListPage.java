package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class SectionListPage {

    private static final double[] COLS = {-1, 140, 240, 56, 120};
    private static final double[] ASSESS_COLS = {-1, 100, 120, 90};

    private VBox root = new VBox(16);
    private String semester;
    private VBox rows = new VBox();
    private TextField search = new TextField();
    private Label message = new Label();
    private boolean opening;
    private int assessSection;
    private String assessName;

    public SectionListPage(String semester) {
        this.semester = semester;
        search.setPromptText("Search code, title or teacher");
        search.setPrefWidth(240);
        search.textProperty().addListener((obs, oldText, newText) -> loadSections());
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
        root.getChildren().add(makeTotals());
        if (opening) {
            root.getChildren().add(makeSectionForm());
        }
        if (assessSection > 0) {
            root.getChildren().add(makeAssessments());
        }

        Button open = new Button("Open section");
        open.getStyleClass().add("btn-small");
        open.setOnAction(e -> {
            opening = true;
            assessSection = 0;
            message.setText("");
            build();
        });
        HBox tools = new HBox(10, search, open);
        tools.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().add(Ui.panel(Ui.panelHead("Sections · " + semester, tools),
                Ui.headRow(COLS, new String[] {"Course", "Teacher", "Class times", "Seats", ""},
                        new boolean[] {false, false, false, true, false}),
                rows));
        loadSections();
    }

    private GridPane makeTotals() {
        int sections = 0;
        int enrolled = 0;
        int capacity = 0;
        int full = 0;
        String sql = "SELECT COUNT(*) AS sections, SUM(enrolled) AS enrolled, SUM(capacity) AS capacity, "
                + "SUM(CASE WHEN seats_left <= 0 THEN 1 ELSE 0 END) AS full_sections "
                + "FROM section_seats_view WHERE semester = ?";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, semester);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                sections = rs.getInt("sections");
                enrolled = rs.getInt("enrolled");
                capacity = rs.getInt("capacity");
                full = rs.getInt("full_sections");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        GridPane cards = new GridPane();
        cards.setHgap(16);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(100.0 / 3);
            cards.getColumnConstraints().add(col);
        }
        cards.add(statCard("Sections", String.valueOf(sections), semester), 0, 0);
        cards.add(statCard("Seats filled", enrolled + " / " + capacity, "across all sections"), 1, 0);
        cards.add(statCard("Full sections", String.valueOf(full), "no seats left"), 2, 0);
        return cards;
    }

    private VBox statCard(String key, String value, String note) {
        VBox card = new VBox(4, Ui.label(key, "panel-title"), Ui.label(value, "stat-value"), Ui.label(note, "hint"));
        card.getStyleClass().add("panel");
        return card;
    }

    private void loadSections() {
        rows.getChildren().clear();
        String find = "%" + search.getText().trim() + "%";
        String sql = "SELECT section_id, course_code, title, section_no, faculty, schedule, capacity, enrolled, seats_left "
                + "FROM section_seats_view WHERE semester = ? "
                + "AND (course_code LIKE ? OR title LIKE ? OR faculty LIKE ?) "
                + "ORDER BY course_code, section_no";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, semester);
            ps.setString(2, find);
            ps.setString(3, find);
            ps.setString(4, find);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int sectionId = rs.getInt("section_id");
                String code = rs.getString("course_code");
                int sectionNo = rs.getInt("section_no");

                Label codeLabel = Ui.label(code, "course-code");
                codeLabel.setMinWidth(Region.USE_PREF_SIZE);
                HBox line = new HBox(8, codeLabel, Ui.label(rs.getString("title"), "info-value"));
                line.setAlignment(Pos.BASELINE_LEFT);
                VBox course = new VBox(3, line, Ui.label("Section " + sectionNo, "hint"));

                Label seats = Ui.number(rs.getInt("enrolled") + " / " + rs.getInt("capacity"), "slot");
                if (rs.getInt("seats_left") <= 0) {
                    seats.getStyleClass().add("danger-text");
                } else if (rs.getInt("seats_left") <= 5) {
                    seats.getStyleClass().add("warn-text");
                }

                Label teacher = Ui.label(rs.getString("faculty"), "slot");
                teacher.setWrapText(true);

                Button assess = new Button("Assessments");
                assess.getStyleClass().add("btn-small");
                assess.setOnAction(e -> {
                    assessSection = sectionId;
                    assessName = code + " Section " + sectionNo;
                    opening = false;
                    message.setText("");
                    build();
                });
                HBox action = new HBox(assess);
                action.setAlignment(Pos.CENTER_RIGHT);

                rows.getChildren().add(Ui.row(COLS, course, teacher,
                        OverviewPage.scheduleBox(rs.getString("schedule")), seats, action));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        if (rows.getChildren().isEmpty()) {
            rows.getChildren().add(Ui.label("No sections match.", "hint"));
        }
    }

    private VBox makeSectionForm() {
        ArrayList<Integer> courseIds = new ArrayList<>();
        ComboBox<String> courseBox = new ComboBox<>();
        ArrayList<Integer> teacherIds = new ArrayList<>();
        ComboBox<String> teacherBox = new ComboBox<>();
        try (Connection con = Database.connect()) {
            ResultSet rs = con.createStatement().executeQuery(
                    "SELECT course_id, course_code, title FROM courses ORDER BY course_code");
            while (rs.next()) {
                courseIds.add(rs.getInt("course_id"));
                courseBox.getItems().add(rs.getString("course_code") + " · " + rs.getString("title"));
            }
            rs = con.createStatement().executeQuery("SELECT faculty_id, full_name FROM faculty ORDER BY full_name");
            while (rs.next()) {
                teacherIds.add(rs.getInt("faculty_id"));
                teacherBox.getItems().add(rs.getString("full_name"));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        courseBox.setPromptText("Pick a course");
        teacherBox.setPromptText("Pick a teacher");

        TextField semesterField = new TextField(semester);
        TextField sectionField = new TextField();
        TextField capacityField = new TextField("40");
        TextField scheduleField = new TextField();
        scheduleField.setPromptText("Sun 08:15 AM (2417), Tue 11:15 AM (2910)");

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(12);
        double[] widths = {40, 35, 25};
        for (double w : widths) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(w);
            form.getColumnConstraints().add(col);
        }
        form.add(Ui.field("Course", courseBox), 0, 0);
        form.add(Ui.field("Teacher", teacherBox), 1, 0);
        form.add(Ui.field("Semester", semesterField), 2, 0);
        form.add(Ui.field("Class times", scheduleField), 0, 1);
        form.add(Ui.field("Section no", sectionField), 1, 1);
        form.add(Ui.field("Capacity", capacityField), 2, 1);

        Label error = Ui.label("", "error-msg");
        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("btn-ghost");
        cancel.setOnAction(e -> {
            opening = false;
            build();
        });
        Button save = new Button("Save section");
        save.getStyleClass().add("btn");
        save.setOnAction(e -> {
            for (TextField f : new TextField[] {semesterField, sectionField, capacityField, scheduleField}) {
                f.getStyleClass().remove("invalid");
            }
            int course = courseBox.getSelectionModel().getSelectedIndex();
            int teacher = teacherBox.getSelectionModel().getSelectedIndex();
            int sectionNo = toNumber(sectionField.getText());
            int capacity = toNumber(capacityField.getText());
            String sem = semesterField.getText().trim();
            if (course < 0 || teacher < 0) {
                error.setText("Pick a course and a teacher.");
                return;
            }
            if (sem.isEmpty()) {
                semesterField.getStyleClass().add("invalid");
                error.setText("Enter the semester, like Fall 2026.");
                return;
            }
            if (sectionNo <= 0) {
                sectionField.getStyleClass().add("invalid");
                error.setText("Section no must be a number.");
                return;
            }
            if (capacity <= 0) {
                capacityField.getStyleClass().add("invalid");
                error.setText("Capacity must be a number.");
                return;
            }
            String schedule = scheduleField.getText().trim();
            if (schedule.length() > 50) {
                scheduleField.getStyleClass().add("invalid");
                error.setText("Class times can be at most 50 characters.");
                return;
            }
            ArrayList<String[]> slots;
            try {
                slots = ClassTimes.parse(schedule);
            } catch (IllegalArgumentException ex) {
                scheduleField.getStyleClass().add("invalid");
                error.setText("Could not read \"" + ex.getMessage() + "\". Write it like Sun 08:15 AM (2417).");
                return;
            }
            String sql = "INSERT INTO sections (course_id, faculty_id, semester, section_no, schedule, capacity) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
            Connection con = null;
            try {
                con = Database.connect();
                con.setAutoCommit(false);
                PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setInt(1, courseIds.get(course));
                ps.setInt(2, teacherIds.get(teacher));
                ps.setString(3, sem);
                ps.setInt(4, sectionNo);
                ps.setString(5, schedule.isEmpty() ? null : schedule);
                ps.setInt(6, capacity);
                ps.executeUpdate();
                ResultSet keys = ps.getGeneratedKeys();
                keys.next();
                int newId = keys.getInt(1);

                PreparedStatement slot = con.prepareStatement(
                        "INSERT INTO class_slots (section_id, day, start_time, end_time, room) VALUES (?, ?, ?, ?, ?)");
                for (String[] s : slots) {
                    slot.setInt(1, newId);
                    slot.setString(2, s[0]);
                    slot.setString(3, s[3]);
                    slot.setString(4, s[4]);
                    slot.setString(5, s[2]);
                    slot.executeUpdate();
                }
                con.commit();
                opening = false;
                message.setText("Opened " + courseBox.getValue().split(" · ")[0] + " section " + sectionNo
                        + " for " + sem + ". Add its assessments next.");
                message.getStyleClass().setAll("label", "notice", "notice-ok");
                build();
            } catch (SQLException ex) {
                try {
                    if (con != null) {
                        con.rollback();
                    }
                } catch (SQLException rollbackError) {
                    System.out.println(rollbackError.getMessage());
                }
                if (ex.getErrorCode() == 1062) {
                    sectionField.getStyleClass().add("invalid");
                    error.setText("Section " + sectionNo + " of this course already exists in " + sem + ".");
                } else {
                    scheduleField.getStyleClass().add("invalid");
                    error.setText(ex.getMessage() + ".");
                }
            } finally {
                if (con != null) {
                    try {
                        con.close();
                    } catch (SQLException closeError) {
                        System.out.println(closeError.getMessage());
                    }
                }
            }
        });

        HBox buttons = new HBox(10, error, Ui.spacer(), cancel, save);
        buttons.setAlignment(Pos.CENTER_LEFT);
        return Ui.panel(Ui.label("New section", "panel-title"), form, buttons);
    }

    private VBox makeAssessments() {
        VBox list = new VBox();
        double total = 0;
        String sql = "SELECT a.assessment_id, a.title, a.max_marks, COUNT(g.grade_id) AS entered "
                + "FROM assessments a LEFT JOIN grades g ON g.assessment_id = a.assessment_id "
                + "WHERE a.section_id = ? GROUP BY a.assessment_id, a.title, a.max_marks "
                + "ORDER BY a.assessment_id";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, assessSection);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int assessmentId = rs.getInt("assessment_id");
                int entered = rs.getInt("entered");
                total += rs.getDouble("max_marks");

                HBox action = new HBox();
                action.setAlignment(Pos.CENTER_RIGHT);
                if (entered == 0) {
                    Button remove = new Button("Remove");
                    remove.getStyleClass().add("btn-ghost");
                    remove.setOnAction(e -> removeAssessment(assessmentId));
                    action.getChildren().add(remove);
                }
                list.getChildren().add(Ui.row(ASSESS_COLS,
                        Ui.label(rs.getString("title"), "info-value"),
                        Ui.number(String.format("%.0f", rs.getDouble("max_marks")), "slot"),
                        Ui.number(entered + " marked", "hint"), action));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        if (list.getChildren().isEmpty()) {
            list.getChildren().add(Ui.label("No assessments yet.", "hint"));
        }

        TextField titleField = new TextField();
        titleField.setPromptText("Title, like Quiz");
        TextField maxField = new TextField();
        maxField.setPromptText("Full marks");
        maxField.setPrefWidth(120);
        Label error = Ui.label("", "error-msg");
        double used = total;
        Button add = new Button("Add");
        add.getStyleClass().add("btn");
        add.setOnAction(e -> addAssessment(titleField, maxField, used, error));
        HBox.setHgrow(titleField, javafx.scene.layout.Priority.ALWAYS);
        HBox addRow = new HBox(10, titleField, maxField, add);
        addRow.setAlignment(Pos.CENTER_LEFT);

        Button done = new Button("Done");
        done.getStyleClass().add("btn-ghost");
        done.setOnAction(e -> {
            assessSection = 0;
            build();
        });

        Label totalLabel = Ui.label("Total " + String.format("%.0f", total) + " of 100",
                total == 100 ? "status-tag" : "warn-tag");
        HBox footer = new HBox(10, error, Ui.spacer(), done);
        footer.setAlignment(Pos.CENTER_LEFT);
        return Ui.panel(Ui.panelHead("Assessments · " + assessName, totalLabel),
                Ui.headRow(ASSESS_COLS, new String[] {"Title", "Full marks", "Entered", ""},
                        new boolean[] {false, true, true, false}),
                list, addRow, footer);
    }

    private void addAssessment(TextField titleField, TextField maxField, double used, Label error) {
        titleField.getStyleClass().remove("invalid");
        maxField.getStyleClass().remove("invalid");
        String title = titleField.getText().trim();
        int max = toNumber(maxField.getText());
        if (title.isEmpty()) {
            titleField.getStyleClass().add("invalid");
            error.setText("Enter a title.");
            return;
        }
        if (max <= 0) {
            maxField.getStyleClass().add("invalid");
            error.setText("Full marks must be a number.");
            return;
        }
        if (used + max > 100) {
            maxField.getStyleClass().add("invalid");
            error.setText("Only " + String.format("%.0f", 100 - used) + " marks are left out of 100.");
            return;
        }
        String sql = "INSERT INTO assessments (section_id, title, max_marks) VALUES (?, ?, ?)";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, assessSection);
            ps.setString(2, title);
            ps.setInt(3, max);
            ps.executeUpdate();
            build();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                titleField.getStyleClass().add("invalid");
                error.setText(title + " already exists for this section.");
            } else {
                error.setText(e.getMessage());
            }
        }
    }

    private void removeAssessment(int assessmentId) {
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement("DELETE FROM assessments WHERE assessment_id = ?")) {
            ps.setInt(1, assessmentId);
            ps.executeUpdate();
        } catch (SQLException e) {
            message.setText("Could not remove it: " + e.getMessage());
            message.getStyleClass().setAll("label", "notice", "notice-error");
        }
        build();
    }

    private int toNumber(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
