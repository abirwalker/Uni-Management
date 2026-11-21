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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class StudentDashboard {

    public static final int MAX_CREDITS = 18;

    private BorderPane root;
    private String studentId;
    private String name = "";
    private String program = "";
    private int intake;
    private int section;
    private Label title;
    private Label subtitle;
    private ScrollPane page;

    public StudentDashboard(String studentId) {
        this.studentId = studentId;
        loadStudent();

        root = new BorderPane();
        root.getStyleClass().add("wash");
        root.setPadding(new Insets(16));
        root.setLeft(makeSidebar());
        root.setCenter(makeMain());
        showPage("Overview");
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
                program = rs.getString("program_name");
                intake = rs.getInt("intake");
                section = rs.getInt("section");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    public static String currentSemester(String studentId) {
        String sql = "SELECT s.semester FROM enrollments e "
                + "JOIN sections s ON e.section_id = s.section_id "
                + "WHERE e.student_id = ? ORDER BY e.enrolled_at DESC LIMIT 1";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("semester");
            }
            ResultSet latest = con.createStatement()
                    .executeQuery("SELECT semester FROM sections ORDER BY section_id DESC LIMIT 1");
            if (latest.next()) {
                return latest.getString("semester");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return "";
    }

    public static String initials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        String result = "";
        for (int i = 0; i < parts.length && result.length() < 2; i++) {
            if (!parts[i].isEmpty()) {
                result += parts[i].charAt(0);
            }
        }
        return result.toUpperCase();
    }

    private VBox makeSidebar() {
        Label roleTag = Ui.label("Student", "role-tag");
        HBox.setMargin(roleTag, new Insets(0, 0, 0, 10));
        HBox brand = new HBox(Ui.label("Uni", "side-brand"), Ui.label("Core", "side-brand", "brand-core"), roleTag);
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
                showPage(((ToggleButton) newItem).getText());
            }
        });

        Label avatar = Ui.label(initials(name), "avatar");
        HBox who = new HBox(10, avatar, new VBox(2, Ui.label(name, "who-name"), Ui.label(studentId, "hint")));
        who.setAlignment(Pos.CENTER_LEFT);

        Button signOut = new Button("Sign out");
        signOut.getStyleClass().add("btn-ghost");
        signOut.setMaxWidth(Double.MAX_VALUE);
        signOut.setOnAction(e -> root.getScene().setRoot(new LoginView().getRoot()));

        Button password = new Button("Password");
        password.getStyleClass().add("btn-ghost");
        password.setMaxWidth(Double.MAX_VALUE);
        password.setOnAction(e -> PasswordDialog.show(root.getScene().getWindow(), studentId));
        HBox.setHgrow(password, Priority.ALWAYS);
        HBox.setHgrow(signOut, Priority.ALWAYS);
        HBox buttons = new HBox(8, password, signOut);

        VBox side = new VBox(18, brand, nav, Ui.spacer(), Ui.themeButton(), who, buttons);
        side.getStyleClass().add("side");
        side.setPrefWidth(240);
        side.setMinWidth(240);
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
        title = Ui.label("", "page-title");
        subtitle = Ui.label("", "intro-text-sm");

        page = new ScrollPane();
        page.setFitToWidth(true);
        page.getStyleClass().add("plain-scroll");

        VBox main = new VBox(20, new VBox(4, title, subtitle), page);
        VBox.setVgrow(page, Priority.ALWAYS);
        main.setPadding(new Insets(12, 0, 0, 32));
        return main;
    }

    private void showPage(String pageName) {
        String semester = currentSemester(studentId);
        title.setText(pageName);
        VBox content;
        if (pageName.equals("Course registration")) {
            subtitle.setText(semester + " · up to " + MAX_CREDITS + " credits");
            content = new RegistrationPage(studentId, semester).getRoot();
        } else if (pageName.equals("Results")) {
            subtitle.setText("Grades use the UGC scale: 80 and above is A+ (4.00)");
            content = new ResultsPage(studentId).getRoot();
        } else if (pageName.equals("Fees")) {
            subtitle.setText("Invoice and payments for " + semester);
            content = new FeesPage(studentId).getRoot();
        } else {
            subtitle.setText(semester + " · " + program + " · Intake " + intake + ", Section " + section);
            content = new OverviewPage(studentId, semester).getRoot();
        }
        content.setPadding(new Insets(0, 18, 20, 0));
        page.setContent(content);
        page.setVvalue(0);
    }
}
