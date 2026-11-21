package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;

import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class RegistrationPage {

    private static final int MIN_CREDITS = 9;
    private static final double[] COLS = {-1, 160, 56, 64, 170};

    private VBox root = new VBox(16);
    private String studentId;
    private String semester;
    private Label message = new Label();
    private TextField search = new TextField();
    private VBox rows = new VBox();
    private ArrayList<Integer> mySections = new ArrayList<>();
    private ArrayList<String> myCourses = new ArrayList<>();
    private ArrayList<String> passed = new ArrayList<>();
    private ArrayList<Integer> droppable = new ArrayList<>();
    private HashMap<String, String> needs = new HashMap<>();
    private double myCredits;

    public RegistrationPage(String studentId, String semester) {
        this.studentId = studentId;
        this.semester = semester;
        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);
        search.setPromptText("Search code, title or teacher");
        search.setPrefWidth(260);
        search.textProperty().addListener((obs, oldText, newText) -> loadSections());
        build();
    }

    public VBox getRoot() {
        return root;
    }

    private void build() {
        loadMine();
        root.getChildren().clear();
        if (!message.getText().isEmpty()) {
            root.getChildren().add(message);
        }
        root.getChildren().addAll(makeLoadCard(), makeSectionsCard());
        loadSections();
    }

    private void loadMine() {
        mySections.clear();
        myCourses.clear();
        passed.clear();
        needs.clear();
        droppable.clear();
        myCredits = 0;
        String sql = "SELECT s.section_id, c.course_code, c.credits, "
                + "(SELECT COUNT(*) FROM grades g WHERE g.enrollment_id = e.enrollment_id) AS marks "
                + "FROM enrollments e "
                + "JOIN sections s ON e.section_id = s.section_id "
                + "JOIN courses c ON s.course_id = c.course_id "
                + "WHERE e.student_id = ? AND s.semester = ?";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setString(2, semester);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                mySections.add(rs.getInt("section_id"));
                myCourses.add(rs.getString("course_code"));
                myCredits += rs.getDouble("credits");
                if (rs.getInt("marks") == 0) {
                    droppable.add(rs.getInt("section_id"));
                }
            }

            PreparedStatement ps2 = con.prepareStatement(
                    "SELECT course_code FROM transcript_view WHERE student_id = ? AND grade_point > 0");
            ps2.setString(1, studentId);
            ResultSet rs2 = ps2.executeQuery();
            while (rs2.next()) {
                passed.add(rs2.getString("course_code"));
            }

            ResultSet rs3 = con.createStatement().executeQuery(
                    "SELECT c.course_code, n.course_code AS needs FROM course_prerequisites p "
                    + "JOIN courses c ON p.course_id = c.course_id "
                    + "JOIN courses n ON p.needs_id = n.course_id");
            while (rs3.next()) {
                String code = rs3.getString("course_code");
                String need = rs3.getString("needs");
                needs.put(code, needs.containsKey(code) ? needs.get(code) + ", " + need : need);
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
    }

    private boolean missingPrerequisite(String code) {
        if (!needs.containsKey(code)) {
            return false;
        }
        for (String need : needs.get(code).split(", ")) {
            if (!passed.contains(need)) {
                return true;
            }
        }
        return false;
    }

    private VBox makeLoadCard() {
        int max = StudentDashboard.MAX_CREDITS;
        ProgressBar bar = new ProgressBar(myCredits / max);
        bar.getStyleClass().add("meter");
        if (myCredits < MIN_CREDITS) {
            bar.getStyleClass().add("warn");
        }
        bar.setMaxWidth(Double.MAX_VALUE);

        String note = myCredits < MIN_CREDITS
                ? "Below the " + MIN_CREDITS + "-credit minimum for a full-time load."
                : "Within the allowed load.";
        Label total = Ui.label(myCredits + " of " + max + " credits", "info-value");
        return Ui.panel(Ui.panelHead("Your load", total), bar, Ui.label(note, "hint"));
    }

    private VBox makeSectionsCard() {
        VBox card = Ui.panel(Ui.panelHead("Offered sections", search),
                Ui.headRow(COLS, new String[] {"Course", "Teacher", "Credits", "Seats", ""},
                        new boolean[] {false, false, true, true, true}),
                rows);
        return card;
    }

    private void loadSections() {
        rows.getChildren().clear();
        String find = "%" + search.getText().trim() + "%";
        String sql = "SELECT v.section_id, v.course_code, v.title, v.section_no, v.faculty, v.schedule, "
                + "v.capacity, v.enrolled, v.seats_left, c.credits "
                + "FROM section_seats_view v JOIN courses c ON v.course_code = c.course_code "
                + "WHERE v.semester = ? AND (v.course_code LIKE ? OR v.title LIKE ? OR v.faculty LIKE ?) "
                + "ORDER BY v.course_code, v.section_no";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, semester);
            ps.setString(2, find);
            ps.setString(3, find);
            ps.setString(4, find);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                rows.getChildren().add(sectionRow(rs.getInt("section_id"), rs.getString("course_code"),
                        rs.getString("title"), rs.getInt("section_no"), rs.getString("faculty"),
                        rs.getDouble("credits"), rs.getInt("enrolled"), rs.getInt("capacity"),
                        rs.getInt("seats_left")));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        if (rows.getChildren().isEmpty()) {
            rows.getChildren().add(Ui.label("No sections found.", "hint"));
        }
    }

    private HBox sectionRow(int sectionId, String code, String title, int sectionNo, String teacher,
                            double credits, int enrolled, int capacity, int seatsLeft) {
        Label codeLabel = Ui.label(code, "course-code");
        codeLabel.setMinWidth(Region.USE_PREF_SIZE);
        HBox line = new HBox(8, codeLabel, Ui.label(title, "info-value"));
        line.setAlignment(Pos.BASELINE_LEFT);
        String sub = "Section " + sectionNo;
        if (needs.containsKey(code)) {
            sub += " · Needs " + needs.get(code);
        }
        VBox course = new VBox(3, line, Ui.label(sub, "hint"));

        Label seats = Ui.number(enrolled + " / " + capacity, "slot");
        if (seatsLeft <= 0) {
            seats.getStyleClass().add("danger-text");
        } else if (seatsLeft <= 5) {
            seats.getStyleClass().add("warn-text");
        }

        Region action;
        if (mySections.contains(sectionId) && droppable.contains(sectionId)) {
            Button drop = new Button("Drop");
            drop.getStyleClass().addAll("btn-ghost", "btn-mini");
            drop.setOnAction(e -> dropSection(sectionId, code, sectionNo));
            HBox both = new HBox(8, Ui.label("Registered", "status-tag"), drop);
            both.setAlignment(Pos.CENTER_RIGHT);
            action = both;
        } else if (mySections.contains(sectionId)) {
            action = Ui.label("Registered", "status-tag");
        } else if (myCourses.contains(code)) {
            action = Ui.label("Taken", "hint");
        } else if (missingPrerequisite(code)) {
            action = Ui.label("Locked", "warn-tag");
        } else if (seatsLeft <= 0) {
            action = Ui.label("Full", "danger-tag");
        } else {
            Button add = new Button("Add");
            add.getStyleClass().add("btn-small");
            add.setOnAction(e -> addSection(sectionId, code, sectionNo, credits));
            action = add;
        }
        HBox actionBox = new HBox(action);
        actionBox.setAlignment(Pos.CENTER_RIGHT);

        return Ui.row(COLS, course, Ui.label(teacher, "slot"), Ui.number(String.valueOf(credits), "slot"),
                seats, actionBox);
    }

    private void addSection(int sectionId, String code, int sectionNo, double credits) {
        if (myCredits + credits > StudentDashboard.MAX_CREDITS) {
            showMessage("Adding " + code + " would take you over " + StudentDashboard.MAX_CREDITS + " credits.", false);
            return;
        }
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO enrollments (student_id, section_id) VALUES (?, ?)")) {
            ps.setString(1, studentId);
            ps.setInt(2, sectionId);
            ps.executeUpdate();

            String invoice = "";
            PreparedStatement check = con.prepareStatement(
                    "SELECT amount FROM fee_invoices WHERE student_id = ? AND semester = ?");
            check.setString(1, studentId);
            check.setString(2, semester);
            ResultSet rs = check.executeQuery();
            if (rs.next()) {
                invoice = " Your invoice for " + semester + " is now " + Ui.taka(rs.getDouble("amount")) + ".";
            }
            showMessage("Added " + code + " section " + sectionNo + "." + invoice, true);
        } catch (SQLException e) {
            showMessage(e.getMessage(), false);
        }
    }

    private void dropSection(int sectionId, String code, int sectionNo) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.initOwner(root.getScene().getWindow());
        confirm.setTitle("Drop course");
        confirm.setHeaderText("Drop " + code + " section " + sectionNo + "?");
        confirm.setContentText("Your seat goes to someone else and the course fee comes off your invoice.");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(
                     "DELETE FROM enrollments WHERE student_id = ? AND section_id = ?")) {
            ps.setString(1, studentId);
            ps.setInt(2, sectionId);
            ps.executeUpdate();

            String invoice = " You have no invoice for " + semester + " now.";
            PreparedStatement check = con.prepareStatement(
                    "SELECT amount FROM fee_invoices WHERE student_id = ? AND semester = ?");
            check.setString(1, studentId);
            check.setString(2, semester);
            ResultSet rs = check.executeQuery();
            if (rs.next()) {
                invoice = " Your invoice for " + semester + " is now " + Ui.taka(rs.getDouble("amount")) + ".";
            }
            showMessage("Dropped " + code + " section " + sectionNo + "." + invoice, true);
        } catch (SQLException e) {
            showMessage(e.getMessage(), false);
        }
    }

    private void showMessage(String text, boolean ok) {
        message.setText(text);
        message.getStyleClass().setAll("label", "notice", ok ? "notice-ok" : "notice-error");
        build();
    }
}
