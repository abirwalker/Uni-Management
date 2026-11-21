package unicore;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class StudentDashboard {

    private static final int MAX_CREDITS = 18;
    private static final double ADMIT_SHARE = 0.5;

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
    private String semester = "";
    private double termCredits;
    private int termCourses;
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

        VBox courseList = makeCourseList();
        VBox stats = new VBox(16, makeCgpaCard(), makeCreditsCard());

        GridPane cards = new GridPane();
        cards.setHgap(16);
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(58);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(42);
        cards.getColumnConstraints().addAll(left, right);
        cards.add(makeFeeCard(), 0, 0);
        cards.add(stats, 1, 0);

        overview = new VBox(16, makeIdStrip(), cards, courseList);

        VBox main = new VBox(24, heading, overview);
        VBox.setVgrow(overview, Priority.ALWAYS);
        main.setPadding(new Insets(12, 8, 8, 32));
        return main;
    }

    private HBox makeIdStrip() {
        Label avatar = new Label(initials(name));
        avatar.getStyleClass().addAll("avatar", "avatar-lg");
        Label nameLabel = new Label(name);
        nameLabel.getStyleClass().add("card-name");
        Label idLabel = new Label(studentId);
        idLabel.getStyleClass().add("card-id");

        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        Label admitted = new Label("Admitted " + admittedOn);
        admitted.getStyleClass().add("hint");
        Label statusTag = new Label(status);
        statusTag.getStyleClass().add("status-tag");

        HBox strip = new HBox(14, avatar, new VBox(2, nameLabel, idLabel), gap, admitted, statusTag);
        strip.setAlignment(Pos.CENTER_LEFT);
        strip.getStyleClass().addAll("panel", "strip");
        return strip;
    }

    private VBox makeFeeCard() {
        Label k = new Label("Midterm admit card");
        k.getStyleClass().add("panel-title");
        Label big = new Label();
        big.getStyleClass().add("focal-big");
        Label text = new Label();
        text.setWrapText(true);
        ProgressBar bar = new ProgressBar(0);
        bar.getStyleClass().add("meter");
        bar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bar, Priority.ALWAYS);
        Label paidLabel = new Label();
        paidLabel.getStyleClass().add("hint");
        HBox meterRow = new HBox(10, bar, paidLabel);
        meterRow.setAlignment(Pos.CENTER_LEFT);

        String sql = "SELECT semester, amount, paid_amount, due_amount FROM invoice_status_view "
                + "WHERE student_id = ? ORDER BY due_date DESC LIMIT 1";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                double amount = rs.getDouble("amount");
                double paid = rs.getDouble("paid_amount");
                double due = rs.getDouble("due_amount");
                double needed = amount * ADMIT_SHARE - paid;
                if (due <= 0) {
                    big.setText("Cleared");
                    big.getStyleClass().add("clear");
                    text.setText("Your fees for " + rs.getString("semester")
                            + " are paid. The admit card can be collected from the exam office.");
                } else if (needed <= 0) {
                    big.setText("Cleared");
                    big.getStyleClass().add("clear");
                    text.setText("The admit card can be collected from the exam office. "
                            + taka(due) + " is still due.");
                } else {
                    big.setText("On hold");
                    big.getStyleClass().add("hold");
                    text.setText("Pay " + taka(Math.ceil(needed)) + " more to release your admit card.");
                }
                bar.setProgress(paid / amount);
                paidLabel.setText(taka(paid) + " of " + taka(amount) + " paid");
            } else {
                big.setText("No invoice yet");
                text.setText("An invoice appears once you register for courses.");
                meterRow.setVisible(false);
            }
        } catch (SQLException e) {
            big.setText("Not available");
            text.setText("Fee status could not be loaded.");
            meterRow.setVisible(false);
            System.out.println(e.getMessage());
        }

        VBox card = new VBox(14, k, big, text, meterRow);
        card.getStyleClass().addAll("panel", "focal");
        return card;
    }

    private String taka(double amount) {
        return "৳" + String.format(Locale.US, "%,.0f", amount);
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
        String sql = "SELECT c.course_code, c.title, c.credits, s.semester, s.section_no, s.schedule, f.full_name "
                + "FROM enrollments e "
                + "JOIN sections s ON e.section_id = s.section_id "
                + "JOIN courses c ON s.course_id = c.course_id "
                + "JOIN faculty f ON s.faculty_id = f.faculty_id "
                + "WHERE e.student_id = ? AND s.semester = ("
                + "  SELECT s2.semester FROM enrollments e2 "
                + "  JOIN sections s2 ON e2.section_id = s2.section_id "
                + "  WHERE e2.student_id = ? ORDER BY e2.enrolled_at DESC LIMIT 1) "
                + "ORDER BY c.course_code";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setString(2, studentId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                rows.getChildren().add(courseRow(rs.getString("course_code"), rs.getString("title"),
                        rs.getInt("section_no"), rs.getString("schedule"), rs.getString("full_name"),
                        rs.getDouble("credits")));
                termCredits += rs.getDouble("credits");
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
            termCourses = rows.getChildren().size();
            totalLabel.setText(termCourses + " courses · " + termCredits + " credits");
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

    private HBox courseRow(String code, String courseTitle, int sectionNo, String schedule, String teacher,
                           double courseCredits) {
        Label codeLabel = new Label(code);
        codeLabel.getStyleClass().add("course-code");
        Label titleLabel = new Label(courseTitle);
        titleLabel.getStyleClass().add("info-value");
        HBox line = new HBox(8, codeLabel, titleLabel);
        line.setAlignment(Pos.BASELINE_LEFT);
        Label sub = new Label("Section " + sectionNo + " · " + schedule + " · " + teacher);
        sub.getStyleClass().add("hint");
        VBox text = new VBox(3, line, sub);
        HBox.setHgrow(text, Priority.ALWAYS);
        Label creditLabel = new Label(courseCredits + " cr");
        creditLabel.getStyleClass().add("hint");

        HBox row = new HBox(12, text, creditLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("course-row");
        return row;
    }

    private VBox makeCgpaCard() {
        return statCard("CGPA", cgpa, credits);
    }

    private VBox makeCreditsCard() {
        return statCard("Credits this semester", String.valueOf(termCredits),
                "of " + MAX_CREDITS + " allowed, " + termCourses + " courses");
    }

    private VBox statCard(String key, String value, String note) {
        Label k = new Label(key);
        k.getStyleClass().add("panel-title");
        Label v = new Label(value);
        v.getStyleClass().add("stat-value");
        Label sub = new Label(note);
        sub.getStyleClass().add("hint");

        VBox card = new VBox(4, k, v, sub);
        card.getStyleClass().add("panel");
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
