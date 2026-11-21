package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class SchedulePage {

    private static final String[] DAYS = {"Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri"};
    private static final double[] COLS = {70, 180, -1, 90};
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a", Locale.US);

    private VBox root;
    private ArrayList<String[]> classes = new ArrayList<>();

    public SchedulePage(int facultyId, String semester) {
        loadClasses(facultyId, semester);
        classes.sort((a, b) -> a[0].compareTo(b[0]));

        VBox rows = new VBox();
        String lastDay = "";
        for (String[] c : classes) {
            String day = c[1].equals(lastDay) ? "" : c[1];
            lastDay = c[1];

            Label codeLabel = Ui.label(c[3], "course-code");
            codeLabel.setMinWidth(Region.USE_PREF_SIZE);
            HBox line = new HBox(8, codeLabel, Ui.label(c[4], "info-value"));
            line.setAlignment(Pos.BASELINE_LEFT);
            VBox course = new VBox(3, line, Ui.label("Section " + c[5], "hint"));

            HBox row = Ui.row(COLS, Ui.label(day, "info-value"), Ui.label(c[2], "slot"), course,
                    Ui.label("Room " + c[6], "slot"));
            if (day.isEmpty()) {
                row.getStyleClass().add("tr-same");
            }
            rows.getChildren().add(row);
        }

        VBox card = Ui.panel(Ui.panelHead("Weekly classes · " + semester,
                Ui.label(classes.size() + " classes a week", "hint")));
        if (classes.isEmpty()) {
            card.getChildren().add(Ui.label("No classes this semester.", "hint"));
        } else {
            card.getChildren().addAll(
                    Ui.headRow(COLS, new String[] {"Day", "Time", "Course", "Room"},
                            new boolean[] {false, false, false, false}),
                    rows);
        }
        root = new VBox(card);
    }

    public VBox getRoot() {
        return root;
    }

    private void loadClasses(int facultyId, String semester) {
        String sql = "SELECT s.section_no, s.schedule, c.course_code, c.title FROM sections s "
                + "JOIN courses c ON s.course_id = c.course_id "
                + "WHERE s.faculty_id = ? AND s.semester = ?";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, facultyId);
            ps.setString(2, semester);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                if (rs.getString("schedule") == null) {
                    continue;
                }
                for (String slot : rs.getString("schedule").split(",")) {
                    addSlot(slot.trim(), rs.getString("course_code"), rs.getString("title"),
                            rs.getString("section_no"));
                }
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private void addSlot(String slot, String code, String title, String sectionNo) {
        String day = slot.substring(0, 3);
        int open = slot.indexOf("(");
        String time = slot.substring(4, open).trim();
        String room = slot.substring(open + 1, slot.indexOf(")"));

        int dayIndex = 0;
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equals(day)) {
                dayIndex = i;
            }
        }
        String start = LocalTime.parse(time.substring(0, 8), TIME).toString();
        String key = dayIndex + " " + start;
        classes.add(new String[] {key, day, time, code, title, sectionNo, room});
    }
}
