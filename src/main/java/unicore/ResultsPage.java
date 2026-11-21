package unicore;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ResultsPage {

    private static final double[] COLS = {80, -1, 64, 64, 56, 56};

    private VBox root;
    private String studentId;
    private VBox rows = new VBox();
    private Label sgpaLabel = Ui.label("", "info-value");

    public ResultsPage(String studentId) {
        this.studentId = studentId;
        ArrayList<String> semesters = loadSemesters();

        if (semesters.isEmpty()) {
            root = new VBox(Ui.panel(Ui.label("No results yet", "info-value"),
                    Ui.label("Your grades show here once your teachers enter marks.", "hint")));
            return;
        }

        ToggleGroup group = new ToggleGroup();
        HBox picker = new HBox();
        picker.getStyleClass().add("seg");
        for (String semester : semesters) {
            ToggleButton button = new ToggleButton(semester);
            button.setToggleGroup(group);
            button.setUserData(semester);
            picker.getChildren().add(button);
        }
        group.selectedToggleProperty().addListener((obs, oldItem, newItem) -> {
            if (newItem == null) {
                group.selectToggle(oldItem);
            } else {
                showSemester((String) newItem.getUserData());
            }
        });

        HBox footer = new HBox(Ui.spacer(), sgpaLabel);
        VBox sheet = Ui.panel(Ui.panelHead("Grade sheet", picker),
                Ui.headRow(COLS, new String[] {"Code", "Course", "Credits", "Marks", "Grade", "Point"},
                        new boolean[] {false, false, true, true, false, true}),
                rows, footer);

        GridPane grid = new GridPane();
        grid.setHgap(16);
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(40);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(60);
        grid.getColumnConstraints().addAll(left, right);
        grid.add(makeCgpaCard(), 0, 0);
        grid.add(makeTrendCard(semesters), 1, 0);

        root = new VBox(16, grid, sheet);
        group.selectToggle(group.getToggles().get(group.getToggles().size() - 1));
    }

    public VBox getRoot() {
        return root;
    }

    private ArrayList<String> loadSemesters() {
        ArrayList<String> list = new ArrayList<>();
        String sql = "SELECT semester FROM transcript_view WHERE student_id = ? "
                + "GROUP BY semester ORDER BY MIN(enrollment_id)";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(rs.getString("semester"));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return list;
    }

    private void showSemester(String semester) {
        rows.getChildren().clear();
        String sql = "SELECT course_code, title, credits, total_marks, letter_grade, grade_point "
                + "FROM transcript_view WHERE student_id = ? AND semester = ? ORDER BY course_code";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setString(2, semester);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Label grade = Ui.label(rs.getString("letter_grade"), "grade");
                if (rs.getDouble("grade_point") == 0) {
                    grade.getStyleClass().add("danger-text");
                }
                rows.getChildren().add(Ui.row(COLS,
                        Ui.label(rs.getString("course_code"), "course-code"),
                        Ui.label(rs.getString("title"), "slot"),
                        Ui.number(rs.getString("credits"), "slot"),
                        Ui.number(rs.getString("total_marks"), "slot"),
                        grade,
                        Ui.number(rs.getString("grade_point"), "slot")));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        String[] sgpa = sgpa(semester);
        sgpaLabel.setText("SGPA " + sgpa[0] + " · " + sgpa[1] + " credits");
    }

    private String[] sgpa(String semester) {
        try (Connection con = Database.connect();
             CallableStatement cs = con.prepareCall("{CALL get_sgpa(?, ?)}")) {
            cs.setString(1, studentId);
            cs.setString(2, semester);
            ResultSet rs = cs.executeQuery();
            if (rs.next()) {
                return new String[] {String.format("%.2f", rs.getDouble("sgpa")), rs.getString("total_credits")};
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return new String[] {"-", "0"};
    }

    private VBox makeCgpaCard() {
        String cgpa = "-";
        String credits = "0";
        try (Connection con = Database.connect();
             CallableStatement cs = con.prepareCall("{CALL get_cgpa(?)}")) {
            cs.setString(1, studentId);
            ResultSet rs = cs.executeQuery();
            if (rs.next()) {
                cgpa = String.format("%.2f", rs.getDouble("cgpa"));
                credits = rs.getString("total_credits");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        return Ui.panel(Ui.label("Cumulative GPA", "panel-title"),
                new VBox(2, Ui.label(cgpa, "big-number"), Ui.label(credits + " credits completed", "hint")));
    }

    private VBox makeTrendCard(ArrayList<String> semesters) {
        VBox trend = new VBox();
        for (String semester : semesters) {
            String[] result = sgpa(semester);
            trend.getChildren().add(Ui.row(new double[] {-1, 100, 60},
                    Ui.label(semester, "slot"), Ui.number(result[1] + " credits", "hint"),
                    Ui.number(result[0], "info-value")));
        }
        return Ui.panel(Ui.label("SGPA by semester", "panel-title"), trend);
    }
}
