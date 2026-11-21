package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class SectionListPage {

    private static final double[] COLS = {-1, 170, 230, 80};

    private VBox root;
    private String semester;
    private VBox rows = new VBox();
    private TextField search = new TextField();

    public SectionListPage(String semester) {
        this.semester = semester;
        search.setPromptText("Search code, title or teacher");
        search.setPrefWidth(260);
        search.textProperty().addListener((obs, oldText, newText) -> loadSections());

        GridPane cards = new GridPane();
        cards.setHgap(16);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(100.0 / 3);
            cards.getColumnConstraints().add(col);
        }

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
        cards.add(statCard("Sections", String.valueOf(sections), semester), 0, 0);
        cards.add(statCard("Seats filled", enrolled + " / " + capacity, "across all sections"), 1, 0);
        cards.add(statCard("Full sections", String.valueOf(full), "no seats left"), 2, 0);

        VBox list = Ui.panel(Ui.panelHead("Sections · " + semester, search),
                Ui.headRow(COLS, new String[] {"Course", "Teacher", "Class times", "Seats"},
                        new boolean[] {false, false, false, true}),
                rows);

        root = new VBox(16, cards, list);
        loadSections();
    }

    public VBox getRoot() {
        return root;
    }

    private VBox statCard(String key, String value, String note) {
        VBox card = new VBox(4, Ui.label(key, "panel-title"), Ui.label(value, "stat-value"), Ui.label(note, "hint"));
        card.getStyleClass().add("panel");
        return card;
    }

    private void loadSections() {
        rows.getChildren().clear();
        String find = "%" + search.getText().trim() + "%";
        String sql = "SELECT course_code, title, section_no, faculty, schedule, capacity, enrolled, seats_left "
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
                Label codeLabel = Ui.label(rs.getString("course_code"), "course-code");
                codeLabel.setMinWidth(Region.USE_PREF_SIZE);
                HBox line = new HBox(8, codeLabel, Ui.label(rs.getString("title"), "info-value"));
                line.setAlignment(Pos.BASELINE_LEFT);
                VBox course = new VBox(3, line, Ui.label("Section " + rs.getInt("section_no"), "hint"));

                Label seats = Ui.number(rs.getInt("enrolled") + " / " + rs.getInt("capacity"), "slot");
                if (rs.getInt("seats_left") <= 0) {
                    seats.getStyleClass().add("danger-text");
                } else if (rs.getInt("seats_left") <= 5) {
                    seats.getStyleClass().add("warn-text");
                }

                Label teacher = Ui.label(rs.getString("faculty"), "slot");
                teacher.setWrapText(true);
                rows.getChildren().add(Ui.row(COLS, course, teacher,
                        OverviewPage.scheduleBox(rs.getString("schedule")), seats));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        if (rows.getChildren().isEmpty()) {
            rows.getChildren().add(Ui.label("No sections match.", "hint"));
        }
    }
}
