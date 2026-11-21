package unicore;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class OverviewPage {

    private static final double ADMIT_SHARE = 0.5;
    private static final double[] COURSE_COLS = {-1, 230, 56};

    private VBox root;
    private String studentId;
    private String semester;
    private double termCredits;
    private int termCourses;

    public OverviewPage(String studentId, String semester) {
        this.studentId = studentId;
        this.semester = semester;

        VBox courseList = makeCourseList();

        GridPane cards = new GridPane();
        cards.setHgap(16);
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(58);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(42);
        cards.getColumnConstraints().addAll(left, right);
        cards.add(makeFeeCard(), 0, 0);
        cards.add(new VBox(16, makeCgpaCard(), makeCreditsCard()), 1, 0);

        root = new VBox(16, makeIdStrip(), cards, courseList);
    }

    public VBox getRoot() {
        return root;
    }

    private HBox makeIdStrip() {
        String name = "";
        String admittedOn = "";
        String status = "";
        String sql = "SELECT full_name, admitted_on, status FROM students WHERE student_id = ?";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                name = rs.getString("full_name");
                admittedOn = rs.getDate("admitted_on").toLocalDate()
                        .format(DateTimeFormatter.ofPattern("d MMM yyyy"));
                status = rs.getString("status");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        Label avatar = Ui.label(StudentDashboard.initials(name), "avatar", "avatar-lg");
        VBox person = new VBox(2, Ui.label(name, "card-name"), Ui.label(studentId, "card-id"));

        HBox strip = new HBox(14, avatar, person, Ui.spacer(),
                Ui.label("Admitted " + admittedOn, "hint"), Ui.label(status, "status-tag"));
        strip.setAlignment(Pos.CENTER_LEFT);
        strip.getStyleClass().addAll("panel", "strip");
        return strip;
    }

    private VBox makeFeeCard() {
        Label big = Ui.label("", "focal-big");
        Label text = new Label();
        text.setWrapText(true);
        ProgressBar bar = new ProgressBar(0);
        bar.getStyleClass().add("meter");
        bar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bar, Priority.ALWAYS);
        Label paidLabel = Ui.label("", "hint");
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
                            + Ui.taka(due) + " is still due.");
                } else {
                    big.setText("On hold");
                    big.getStyleClass().add("hold");
                    text.setText("Pay " + Ui.taka(Math.ceil(needed)) + " more to release your admit card.");
                }
                bar.setProgress(paid / amount);
                paidLabel.setText(Ui.taka(paid) + " of " + Ui.taka(amount) + " paid");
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

        VBox card = Ui.panel(Ui.label("Midterm admit card", "panel-title"), big, text, Ui.spacer(), meterRow);
        card.getStyleClass().add("focal");
        return card;
    }

    private VBox makeCgpaCard() {
        String cgpa = "-";
        String note = "No graded courses yet";
        try (Connection con = Database.connect();
             CallableStatement cs = con.prepareCall("{CALL get_cgpa(?)}")) {
            cs.setString(1, studentId);
            ResultSet rs = cs.executeQuery();
            if (rs.next()) {
                cgpa = String.format("%.2f", rs.getDouble("cgpa"));
                note = rs.getString("total_credits") + " credits completed";
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return statCard("CGPA", cgpa, note);
    }

    private VBox makeCreditsCard() {
        return statCard("Credits this semester", String.valueOf(termCredits),
                "of " + StudentDashboard.MAX_CREDITS + " allowed, " + termCourses + " courses");
    }

    private VBox statCard(String key, String value, String note) {
        VBox card = new VBox(4, Ui.label(key, "panel-title"), Ui.label(value, "stat-value"), Ui.label(note, "hint"));
        card.getStyleClass().add("panel");
        return card;
    }

    private VBox makeCourseList() {
        VBox rows = new VBox();
        String sql = "SELECT c.course_code, c.title, c.credits, s.section_no, s.schedule, f.full_name "
                + "FROM enrollments e "
                + "JOIN sections s ON e.section_id = s.section_id "
                + "JOIN courses c ON s.course_id = c.course_id "
                + "JOIN faculty f ON s.faculty_id = f.faculty_id "
                + "WHERE e.student_id = ? AND s.semester = ? "
                + "ORDER BY c.course_code";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setString(2, semester);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                rows.getChildren().add(courseRow(rs.getString("course_code"), rs.getString("title"),
                        rs.getString("full_name") + " · Section " + rs.getInt("section_no"),
                        rs.getString("schedule"), rs.getDouble("credits")));
                termCredits += rs.getDouble("credits");
                termCourses++;
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        Label summary = Ui.label(termCourses + " courses · " + termCredits + " credits", "hint");
        VBox card = Ui.panel(Ui.panelHead("This semester · " + semester, summary));
        if (termCourses == 0) {
            card.getChildren().add(Ui.label("You are not registered for any courses yet.", "hint"));
        } else {
            card.getChildren().addAll(
                    Ui.headRow(COURSE_COLS, new String[] {"Course", "Class times", "Credits"},
                            new boolean[] {false, false, true}),
                    rows);
        }
        return card;
    }

    private HBox courseRow(String code, String courseTitle, String teacher, String schedule, double credits) {
        Label codeLabel = Ui.label(code, "course-code");
        codeLabel.setMinWidth(Region.USE_PREF_SIZE);
        HBox line = new HBox(8, codeLabel, Ui.label(courseTitle, "info-value"));
        line.setAlignment(Pos.BASELINE_LEFT);
        VBox course = new VBox(3, line, Ui.label(teacher, "hint"));
        return Ui.row(COURSE_COLS, course, scheduleBox(schedule), Ui.number(String.valueOf(credits), "slot"));
    }

    public static VBox scheduleBox(String schedule) {
        VBox times = new VBox(3);
        if (schedule != null) {
            for (String slot : schedule.split(",")) {
                times.getChildren().add(Ui.label(slot.trim().replace("(", "· Room ").replace(")", ""), "slot"));
            }
        }
        return times;
    }
}
