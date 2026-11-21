package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.function.Consumer;

import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;

public class SectionPicker {

    private HBox box = new HBox();
    private ToggleGroup group = new ToggleGroup();
    private ArrayList<Integer> ids = new ArrayList<>();
    private ArrayList<String> names = new ArrayList<>();

    public SectionPicker(int facultyId, String semester, Consumer<Integer> onPick) {
        box.getStyleClass().add("seg");
        String sql = "SELECT s.section_id, s.section_no, c.course_code, c.title FROM sections s "
                + "JOIN courses c ON s.course_id = c.course_id "
                + "WHERE s.faculty_id = ? AND s.semester = ? ORDER BY c.course_code";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, facultyId);
            ps.setString(2, semester);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                ToggleButton button = new ToggleButton(rs.getString("course_code") + " · " + rs.getInt("section_no"));
                button.setToggleGroup(group);
                button.setUserData(rs.getInt("section_id"));
                box.getChildren().add(button);
                ids.add(rs.getInt("section_id"));
                names.add(rs.getString("title") + ", Section " + rs.getInt("section_no"));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        group.selectedToggleProperty().addListener((obs, oldItem, newItem) -> {
            if (newItem == null) {
                group.selectToggle(oldItem);
            } else {
                onPick.accept((Integer) newItem.getUserData());
            }
        });
    }

    public HBox getBox() {
        return box;
    }

    public boolean isEmpty() {
        return ids.isEmpty();
    }

    public String nameOf(int sectionId) {
        int i = ids.indexOf(sectionId);
        return i < 0 ? "" : names.get(i);
    }

    public void select(int sectionId) {
        for (Toggle toggle : group.getToggles()) {
            if (toggle.getUserData().equals(sectionId)) {
                group.selectToggle(toggle);
                return;
            }
        }
        group.selectToggle(group.getToggles().get(0));
    }
}
