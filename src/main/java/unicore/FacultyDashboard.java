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

public class FacultyDashboard {

    private BorderPane root;
    private int facultyId;
    private String name = "";
    private String designation = "";
    private String department = "";
    private String email = "";
    private Label title;
    private Label subtitle;
    private ScrollPane page;
    private ToggleButton marksTab;
    private int markSection;

    public FacultyDashboard(int facultyId) {
        this.facultyId = facultyId;
        loadFaculty();

        root = new BorderPane();
        root.getStyleClass().add("wash");
        root.setPadding(new Insets(16));
        root.setLeft(makeSidebar());
        root.setCenter(makeMain());
        showPage("My sections");
    }

    public Parent getRoot() {
        return root;
    }

    private void loadFaculty() {
        String sql = "SELECT f.full_name, f.designation, f.email, d.dept_code "
                + "FROM faculty f JOIN departments d ON f.dept_id = d.dept_id "
                + "WHERE f.faculty_id = ?";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, facultyId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                name = rs.getString("full_name");
                designation = rs.getString("designation");
                department = rs.getString("dept_code");
                email = rs.getString("email");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    public static String currentSemester(int facultyId) {
        String sql = "SELECT semester FROM sections WHERE faculty_id = ? ORDER BY section_id DESC LIMIT 1";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, facultyId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("semester");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return "";
    }

    private VBox makeSidebar() {
        Label roleTag = Ui.label("Faculty", "role-tag");
        HBox.setMargin(roleTag, new Insets(0, 0, 0, 10));
        HBox brand = new HBox(Ui.label("Uni", "side-brand"), Ui.label("Core", "side-brand", "brand-core"), roleTag);
        brand.setAlignment(Pos.CENTER_LEFT);

        ToggleGroup navGroup = new ToggleGroup();
        marksTab = navButton("Marks", navGroup, false);
        VBox nav = new VBox(4,
                navButton("My sections", navGroup, true),
                navButton("Schedule", navGroup, false),
                marksTab,
                navButton("Results", navGroup, false));
        navGroup.selectedToggleProperty().addListener((obs, oldItem, newItem) -> {
            if (newItem == null) {
                navGroup.selectToggle(oldItem);
            } else {
                showPage(((ToggleButton) newItem).getText());
            }
        });

        Label avatar = Ui.label(StudentDashboard.initials(name), "avatar");
        Label nameLabel = Ui.label(name, "who-name");
        HBox who = new HBox(10, avatar, new VBox(2, nameLabel, Ui.label(designation, "hint")));
        who.setAlignment(Pos.CENTER_LEFT);

        Button signOut = new Button("Sign out");
        signOut.getStyleClass().add("btn-ghost");
        signOut.setMaxWidth(Double.MAX_VALUE);
        signOut.setOnAction(e -> root.getScene().setRoot(new LoginView().getRoot()));

        Button password = new Button("Password");
        password.getStyleClass().add("btn-ghost");
        password.setMaxWidth(Double.MAX_VALUE);
        password.setOnAction(e -> PasswordDialog.show(root.getScene().getWindow(), email));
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
        String semester = currentSemester(facultyId);
        title.setText(pageName);
        if (pageName.equals("Schedule")) {
            subtitle.setText(semester + " · your classes for the week");
            setContent(new SchedulePage(facultyId, semester).getRoot());
        } else if (pageName.equals("Marks")) {
            subtitle.setText(semester + " · pick a section and an assessment");
            setContent(new MarksPage(facultyId, semester, markSection, name).getRoot());
        } else if (pageName.equals("Results")) {
            subtitle.setText(semester + " · grade summary for each section");
            setContent(new GradeSummaryPage(facultyId, semester).getRoot());
        } else {
            subtitle.setText(semester + " · " + designation + ", " + department);
            setContent(new SectionsPage(facultyId, semester, this).getRoot());
        }
    }

    public void openMarks(int sectionId) {
        markSection = sectionId;
        marksTab.setSelected(true);
    }

    private void setContent(VBox content) {
        content.setPadding(new Insets(0, 18, 20, 0));
        page.setContent(content);
        page.setVvalue(0);
    }
}
