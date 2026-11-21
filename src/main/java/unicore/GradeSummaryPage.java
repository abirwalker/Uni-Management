package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class GradeSummaryPage {

    private static final double[] GRADE_COLS = {40, -1, 40};
    private static final double[] STUDENT_COLS = {120, -1, 56, 50};

    private VBox root;
    private SectionPicker picker;
    private VBox content = new VBox(16);
    private Label sectionName = Ui.label("", "hint");

    public GradeSummaryPage(int facultyId, String semester) {
        picker = new SectionPicker(facultyId, semester, id -> showSection(id));
        if (picker.isEmpty()) {
            root = new VBox(Ui.panel(Ui.label("No sections this semester", "info-value")));
            return;
        }

        HBox strip = new HBox(14, picker.getBox(), Ui.spacer(), sectionName);
        strip.setAlignment(Pos.CENTER_LEFT);
        strip.getStyleClass().addAll("panel", "strip");

        root = new VBox(16, strip, content);
        picker.select(0);
    }

    public VBox getRoot() {
        return root;
    }

    private void showSection(int sectionId) {
        sectionName.setText(picker.nameOf(sectionId));
        content.getChildren().clear();

        int enrolled = 0;
        int graded = 0;
        int passed = 0;
        String average = "-";
        String highest = "-";
        String lowest = "-";
        VBox gradeRows = new VBox();
        VBox studentRows = new VBox();

        try (Connection con = Database.connect()) {
            PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) AS n FROM enrollments WHERE section_id = ?");
            ps.setInt(1, sectionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                enrolled = rs.getInt("n");
            }

            ps = con.prepareStatement("SELECT COUNT(*) AS n, AVG(t.total_marks) AS avg_marks, "
                    + "MAX(t.total_marks) AS high, MIN(t.total_marks) AS low, "
                    + "SUM(CASE WHEN t.grade_point > 0 THEN 1 ELSE 0 END) AS passed "
                    + "FROM transcript_view t JOIN enrollments e ON t.enrollment_id = e.enrollment_id "
                    + "WHERE e.section_id = ?");
            ps.setInt(1, sectionId);
            rs = ps.executeQuery();
            if (rs.next() && rs.getInt("n") > 0) {
                graded = rs.getInt("n");
                passed = rs.getInt("passed");
                average = String.format("%.1f", rs.getDouble("avg_marks"));
                highest = String.format("%.0f", rs.getDouble("high"));
                lowest = String.format("%.0f", rs.getDouble("low"));
            }

            ps = con.prepareStatement("SELECT gs.letter_grade, COUNT(x.enrollment_id) AS students "
                    + "FROM grade_scales gs LEFT JOIN "
                    + "(SELECT t.enrollment_id, t.letter_grade FROM transcript_view t "
                    + "JOIN enrollments e ON t.enrollment_id = e.enrollment_id WHERE e.section_id = ?) x "
                    + "ON x.letter_grade = gs.letter_grade "
                    + "GROUP BY gs.letter_grade, gs.min_marks ORDER BY gs.min_marks DESC");
            ps.setInt(1, sectionId);
            rs = ps.executeQuery();
            while (rs.next()) {
                int count = rs.getInt("students");
                ProgressBar bar = new ProgressBar(graded == 0 ? 0 : (double) count / graded);
                bar.getStyleClass().add("meter");
                if (rs.getString("letter_grade").equals("F")) {
                    bar.getStyleClass().add("warn");
                }
                HBox row = Ui.row(GRADE_COLS, Ui.label(rs.getString("letter_grade"), "grade"),
                        bar, Ui.number(String.valueOf(count), "slot"));
                row.getStyleClass().add("tr-tight");
                gradeRows.getChildren().add(row);
            }

            ps = con.prepareStatement("SELECT s.student_id, s.full_name, t.total_marks, t.letter_grade "
                    + "FROM enrollments e JOIN students s ON e.student_id = s.student_id "
                    + "LEFT JOIN transcript_view t ON t.enrollment_id = e.enrollment_id "
                    + "WHERE e.section_id = ? ORDER BY t.total_marks DESC, s.student_id");
            ps.setInt(1, sectionId);
            rs = ps.executeQuery();
            while (rs.next()) {
                String grade = rs.getString("letter_grade");
                Label gradeLabel = Ui.label(grade == null ? "-" : grade, "grade");
                if ("F".equals(grade)) {
                    gradeLabel.getStyleClass().add("danger-text");
                }
                String total = rs.getString("total_marks") == null ? "-"
                        : String.format("%.0f", rs.getDouble("total_marks"));
                studentRows.getChildren().add(Ui.row(STUDENT_COLS,
                        Ui.label(rs.getString("student_id"), "card-id"),
                        Ui.label(rs.getString("full_name"), "slot"),
                        Ui.number(total, "slot"), gradeLabel));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        GridPane stats = new GridPane();
        stats.setHgap(16);
        for (int i = 0; i < 4; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(25);
            stats.getColumnConstraints().add(col);
        }
        stats.add(statCard("Average", average, "out of 100"), 0, 0);
        stats.add(statCard("Highest", highest, "marks"), 1, 0);
        stats.add(statCard("Lowest", lowest, "marks"), 2, 0);
        stats.add(statCard("Passed", passed + " / " + graded, enrolled + " enrolled"), 3, 0);

        VBox gradeCard = Ui.panel(Ui.label("Grade spread", "panel-title"), gradeRows);
        VBox studentCard = Ui.panel(Ui.panelHead("Students", publishedTag(sectionId)),
                Ui.headRow(STUDENT_COLS, new String[] {"ID", "Name", "Total", "Grade"},
                        new boolean[] {false, false, true, false}),
                studentRows);

        GridPane lower = new GridPane();
        lower.setHgap(16);
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(40);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(60);
        lower.getColumnConstraints().addAll(left, right);
        lower.add(gradeCard, 0, 0);
        lower.add(studentCard, 1, 0);

        content.getChildren().addAll(stats, lower);
    }

    private Label publishedTag(int sectionId) {
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM published_sections WHERE section_id = ?")) {
            ps.setInt(1, sectionId);
            ResultSet rs = ps.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                return Ui.label("Published", "status-tag");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return Ui.label("Not published yet", "warn-tag");
    }

    private VBox statCard(String key, String value, String note) {
        VBox card = new VBox(4, Ui.label(key, "panel-title"), Ui.label(value, "stat-value"), Ui.label(note, "hint"));
        card.getStyleClass().add("panel");
        return card;
    }
}
