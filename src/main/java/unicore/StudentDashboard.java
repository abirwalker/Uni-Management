package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class StudentDashboard {

    private BorderPane root;
    private String studentId;
    private String name = "";
    private String details = "";
    private Label title;
    private Label subtitle;

    public StudentDashboard(String studentId) {
        this.studentId = studentId;
        loadStudent();

        root = new BorderPane();
        root.getStyleClass().add("wash");
        root.setPadding(new Insets(16));
        root.setLeft(makeSidebar());
        root.setCenter(makeMain());
    }

    public Parent getRoot() {
        return root;
    }

    private void loadStudent() {
        String sql = "SELECT s.full_name, p.program_name, s.intake, s.section "
                + "FROM students s JOIN programs p ON s.program_id = p.program_id "
                + "WHERE s.student_id = ?";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                name = rs.getString("full_name");
                details = rs.getString("program_name") + " · Intake " + rs.getInt("intake")
                        + ", Section " + rs.getInt("section");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private VBox makeSidebar() {
        Label uni = new Label("Uni");
        uni.getStyleClass().add("side-brand");
        Label core = new Label("Core");
        core.getStyleClass().addAll("side-brand", "brand-core");
        Label roleTag = new Label("Student");
        roleTag.getStyleClass().add("role-tag");
        HBox.setMargin(roleTag, new Insets(0, 0, 0, 10));
        HBox brand = new HBox(uni, core, roleTag);
        brand.setAlignment(Pos.CENTER_LEFT);

        ToggleGroup navGroup = new ToggleGroup();
        VBox nav = new VBox(4,
                navButton("Overview", navGroup, true),
                navButton("Course registration", navGroup, false),
                navButton("Results", navGroup, false),
                navButton("Fees", navGroup, false));
        navGroup.selectedToggleProperty().addListener((obs, oldItem, newItem) -> {
            if (newItem == null) {
                navGroup.selectToggle(oldItem);
            } else {
                title.setText(((ToggleButton) newItem).getText());
            }
        });

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label avatar = new Label(initials(name));
        avatar.getStyleClass().add("avatar");
        Label nameLabel = new Label(name);
        nameLabel.getStyleClass().add("who-name");
        Label idLabel = new Label(studentId);
        idLabel.getStyleClass().add("hint");
        HBox who = new HBox(10, avatar, new VBox(2, nameLabel, idLabel));
        who.setAlignment(Pos.CENTER_LEFT);

        Button signOut = new Button("Sign out");
        signOut.getStyleClass().add("btn-ghost");
        signOut.setMaxWidth(Double.MAX_VALUE);
        signOut.setOnAction(e -> root.getScene().setRoot(new LoginView().getRoot()));

        VBox side = new VBox(18, brand, nav, spacer, who, signOut);
        side.getStyleClass().add("side");
        side.setPrefWidth(240);
        return side;
    }

    private ToggleButton navButton(String text, ToggleGroup group, boolean selected) {
        ToggleButton button = new ToggleButton(text);
        button.getStyleClass().add("nav-item");
        button.setToggleGroup(group);
        button.setSelected(selected);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        return button;
    }

    private VBox makeMain() {
        title = new Label("Overview");
        title.getStyleClass().add("page-title");
        subtitle = new Label(details);
        subtitle.getStyleClass().add("intro-text-sm");

        VBox main = new VBox(4, title, subtitle);
        main.setPadding(new Insets(12, 8, 8, 32));
        return main;
    }

    private String initials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        String result = "";
        for (int i = 0; i < parts.length && result.length() < 2; i++) {
            if (!parts[i].isEmpty()) {
                result += parts[i].charAt(0);
            }
        }
        return result.toUpperCase();
    }
}
