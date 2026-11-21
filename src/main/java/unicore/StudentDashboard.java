package unicore;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class StudentDashboard {

    private BorderPane root;
    private String studentId;
    private String name = "";
    private String program = "";
    private int intake;
    private int section;
    private String admittedOn = "";
    private String status = "";
    private String cgpa = "";
    private String credits = "";
    private Label title;
    private Label subtitle;
    private VBox overview;

    public StudentDashboard(String studentId) {
        this.studentId = studentId;
        loadStudent();
        loadCgpa();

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
        String sql = "SELECT s.full_name, p.program_name, s.intake, s.section, s.admitted_on, s.status "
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
                admittedOn = rs.getDate("admitted_on").toLocalDate()
                        .format(DateTimeFormatter.ofPattern("d MMM yyyy"));
                status = rs.getString("status");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private void loadCgpa() {
        try (Connection con = Database.connect();
             CallableStatement cs = con.prepareCall("{CALL get_cgpa(?)}")) {
            cs.setString(1, studentId);
            ResultSet rs = cs.executeQuery();
            if (rs.next()) {
                cgpa = String.format("%.2f", rs.getDouble("cgpa"));
                credits = rs.getString("total_credits") + " credits completed";
            } else {
                cgpa = "-";
                credits = "No graded courses yet";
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
                String page = ((ToggleButton) newItem).getText();
                title.setText(page);
                overview.setVisible(page.equals("Overview"));
                overview.setManaged(page.equals("Overview"));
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
        subtitle = new Label(program + " · Intake " + intake + ", Section " + section);
        subtitle.getStyleClass().add("intro-text-sm");
        VBox heading = new VBox(4, title, subtitle);

        VBox idCard = makeIdCard();
        VBox cgpaCard = makeCgpaCard();
        HBox cards = new HBox(16, idCard, cgpaCard);
        HBox.setHgrow(idCard, Priority.ALWAYS);
        overview = new VBox(16, cards, makeCourseList());

        VBox main = new VBox(24, heading, overview);
        VBox.setVgrow(overview, Priority.ALWAYS);
        main.setPadding(new Insets(12, 8, 8, 32));
        return main;
    }

    private VBox makeIdCard() {
        Label cardTitle = new Label("Student ID card");
        cardTitle.getStyleClass().add("panel-title");
        Label statusTag = new Label(status);
        statusTag.getStyleClass().add("status-tag");
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox top = new HBox(cardTitle, gap, statusTag);
        top.setAlignment(Pos.CENTER_LEFT);

        Label avatar = new Label(initials(name));
        avatar.getStyleClass().addAll("avatar", "avatar-lg");
        Label nameLabel = new Label(name);
        nameLabel.getStyleClass().add("card-name");
        Label idLabel = new Label(studentId);
        idLabel.getStyleClass().add("card-id");
        HBox person = new HBox(14, avatar, new VBox(2, nameLabel, idLabel));
        person.setAlignment(Pos.CENTER_LEFT);

        GridPane info = new GridPane();
        info.setHgap(32);
        info.setVgap(10);
        addInfo(info, 0, 0, "Program", program);
        addInfo(info, 1, 0, "Admitted", admittedOn);
        addInfo(info, 0, 1, "Intake", String.valueOf(intake));
        addInfo(info, 1, 1, "Section", String.valueOf(section));

        VBox card = new VBox(18, top, person, info);
        card.getStyleClass().add("panel");
        return card;
    }

    private void addInfo(GridPane grid, int col, int row, String key, String value) {
        Label k = new Label(key);
        k.getStyleClass().add("hint");
        Label v = new Label(value);
        v.getStyleClass().add("info-value");
        grid.add(new VBox(2, k, v), col, row);
    }

    private VBox makeCourseList() {
        Label listTitle = new Label("This semester");
        listTitle.getStyleClass().add("panel-title");
        Label totalLabel = new Label();
        totalLabel.getStyleClass().add("hint");
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox top = new HBox(listTitle, gap, totalLabel);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox rows = new VBox();
        String sql = "SELECT c.course_code, c.title, c.credits, s.semester, s.schedule, f.full_name "
                + "FROM enrollments e "
                + "JOIN sections s ON e.section_id = s.section_id "
                + "JOIN courses c ON s.course_id = c.course_id "
                + "JOIN faculty f ON s.faculty_id = f.faculty_id "
                + "WHERE e.student_id = ? AND s.semester = ("
                + "  SELECT s2.semester FROM enrollments e2 "
                + "  JOIN sections s2 ON e2.section_id = s2.section_id "
                + "  WHERE e2.student_id = ? ORDER BY e2.enrolled_at DESC LIMIT 1) "
                + "ORDER BY c.course_code";
        double total = 0;
        String semester = "";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setString(2, studentId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                rows.getChildren().add(courseRow(rs.getString("course_code"), rs.getString("title"),
                        rs.getString("full_name"), rs.getString("schedule"), rs.getDouble("credits")));
                total += rs.getDouble("credits");
                semester = rs.getString("semester");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        if (rows.getChildren().isEmpty()) {
            Label empty = new Label("You are not registered for any courses yet.");
            empty.getStyleClass().add("hint");
            rows.getChildren().add(empty);
        } else {
            listTitle.setText("This semester · " + semester);
            totalLabel.setText(rows.getChildren().size() + " courses · " + total + " credits");
        }

        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("plain-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox card = new VBox(12, top, scroll);
        card.getStyleClass().add("panel");
        VBox.setVgrow(card, Priority.ALWAYS);
        return card;
    }

    private HBox courseRow(String code, String courseTitle, String teacher, String schedule, double courseCredits) {
        Label codeLabel = new Label(code);
        codeLabel.getStyleClass().add("course-code");
        codeLabel.setMinWidth(76);
        Label titleLabel = new Label(courseTitle);
        titleLabel.getStyleClass().add("info-value");
        Label sub = new Label(teacher + " · " + schedule);
        sub.getStyleClass().add("hint");
        VBox text = new VBox(2, titleLabel, sub);
        HBox.setHgrow(text, Priority.ALWAYS);
        Label creditLabel = new Label(courseCredits + " cr");
        creditLabel.getStyleClass().add("hint");

        HBox row = new HBox(12, codeLabel, text, creditLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("course-row");
        return row;
    }

    private VBox makeCgpaCard() {
        Label k = new Label("CGPA");
        k.getStyleClass().add("panel-title");
        Label v = new Label(cgpa);
        v.getStyleClass().add("stat-value");
        Label sub = new Label(credits);
        sub.getStyleClass().add("hint");

        VBox card = new VBox(6, k, v, sub);
        card.getStyleClass().add("panel");
        card.setPrefWidth(240);
        card.setMinWidth(200);
        return card;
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
