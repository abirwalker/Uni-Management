package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class SectionsPage {

    private static final double[] COLS = {-1, 230, 56, 80, 80};

    private VBox root;
    private int facultyId;
    private String semester;
    private FacultyDashboard dashboard;
    private int sectionCount;
    private int studentCount;
    private double creditLoad;

    public SectionsPage(int facultyId, String semester, FacultyDashboard dashboard) {
        this.facultyId = facultyId;
        this.semester = semester;
        this.dashboard = dashboard;

        VBox list = makeSectionList();

        GridPane cards = new GridPane();
        cards.setHgap(16);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(100.0 / 3);
            cards.getColumnConstraints().add(col);
        }
        cards.add(statCard("Sections", String.valueOf(sectionCount), semester), 0, 0);
        cards.add(statCard("Students", String.valueOf(studentCount), "across all sections"), 1, 0);
        cards.add(statCard("Teaching load", String.valueOf(creditLoad), "credits"), 2, 0);

        root = new VBox(16, cards, list);
    }

    public VBox getRoot() {
        return root;
    }

    private VBox statCard(String key, String value, String note) {
        VBox card = new VBox(4, Ui.label(key, "panel-title"), Ui.label(value, "stat-value"), Ui.label(note, "hint"));
        card.getStyleClass().add("panel");
        return card;
    }

    private VBox makeSectionList() {
        VBox rows = new VBox();
        String sql = "SELECT s.section_id, c.course_code, c.title, c.credits, s.section_no, s.schedule, s.capacity, "
                + "COUNT(e.enrollment_id) AS enrolled "
                + "FROM sections s "
                + "JOIN courses c ON s.course_id = c.course_id "
                + "LEFT JOIN enrollments e ON e.section_id = s.section_id "
                + "WHERE s.faculty_id = ? AND s.semester = ? "
                + "GROUP BY s.section_id, c.course_code, c.title, c.credits, s.section_no, s.schedule, s.capacity "
                + "ORDER BY c.course_code";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, facultyId);
            ps.setString(2, semester);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int enrolled = rs.getInt("enrolled");
                rows.getChildren().add(sectionRow(rs.getInt("section_id"), rs.getString("course_code"), rs.getString("title"),
                        rs.getInt("section_no"), rs.getString("schedule"), rs.getDouble("credits"),
                        enrolled, rs.getInt("capacity")));
                sectionCount++;
                studentCount += enrolled;
                creditLoad += rs.getDouble("credits");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        VBox card = Ui.panel(Ui.panelHead("Sections · " + semester, null));
        if (sectionCount == 0) {
            card.getChildren().add(Ui.label("You have no sections this semester.", "hint"));
        } else {
            card.getChildren().addAll(
                    Ui.headRow(COLS, new String[] {"Course", "Class times", "Credits", "Students", ""},
                            new boolean[] {false, false, true, true, false}),
                    rows);
        }
        return card;
    }

    private HBox sectionRow(int sectionId, String code, String courseTitle, int sectionNo, String schedule,
                            double credits, int enrolled, int capacity) {
        Label codeLabel = Ui.label(code, "course-code");
        codeLabel.setMinWidth(Region.USE_PREF_SIZE);
        HBox line = new HBox(8, codeLabel, Ui.label(courseTitle, "info-value"));
        line.setAlignment(Pos.BASELINE_LEFT);
        VBox course = new VBox(3, line, Ui.label("Section " + sectionNo, "hint"));

        Button marks = new Button("Marks");
        marks.getStyleClass().add("btn-small");
        marks.setOnAction(e -> dashboard.openMarks(sectionId));
        HBox action = new HBox(marks);
        action.setAlignment(Pos.CENTER_RIGHT);

        return Ui.row(COLS, course, OverviewPage.scheduleBox(schedule),
                Ui.number(String.valueOf(credits), "slot"),
                Ui.number(enrolled + " / " + capacity, "slot"), action);
    }
}
