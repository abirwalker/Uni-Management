package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class StudentListPage {

    private static final double[] COLS = {120, -1, 150, 110, 80};

    private VBox root;
    private VBox rows = new VBox();
    private Label countLabel = Ui.label("", "hint");
    private TextField search = new TextField();

    public StudentListPage() {
        search.setPromptText("Search ID or name");
        search.setPrefWidth(260);
        search.textProperty().addListener((obs, oldText, newText) -> loadStudents());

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

        VBox list = Ui.panel(Ui.panelHead("All students", search),
                Ui.headRow(COLS, new String[] {"ID", "Name", "Program", "Intake", "Status"},
                        new boolean[] {false, false, false, false, false}),
                rows, countLabel);

        root = new VBox(16, cards, list);
        loadStudents();
    }

    public VBox getRoot() {
        return root;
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
}
