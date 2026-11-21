package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class FeesPage {

    private static final double[] PAY_COLS = {96, -1, 70, 84};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy");

    private VBox root;
    private String studentId;

    public FeesPage(String studentId) {
        this.studentId = studentId;

        GridPane grid = new GridPane();
        grid.setHgap(16);
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(40);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(60);
        grid.getColumnConstraints().addAll(left, right);
        grid.add(makeInvoice(), 0, 0);
        grid.add(makePayments(), 1, 0);

        root = new VBox(grid);
    }

    public VBox getRoot() {
        return root;
    }

    private VBox makeInvoice() {
        String sql = "SELECT semester, amount, paid_amount, due_amount, due_date, status "
                + "FROM invoice_status_view WHERE student_id = ? ORDER BY due_date DESC LIMIT 1";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                double amount = rs.getDouble("amount");
                double paid = rs.getDouble("paid_amount");
                double due = rs.getDouble("due_amount");
                String status = rs.getString("status");

                Label tag = Ui.label(status, status.equals("Paid") ? "status-tag" : "warn-tag");
                ProgressBar bar = new ProgressBar(paid / amount);
                bar.getStyleClass().add("meter");
                bar.setMaxWidth(Double.MAX_VALUE);

                Label dueLabel = Ui.number(Ui.taka(due), "info-value");
                if (due > 0) {
                    dueLabel.getStyleClass().add("warn-text");
                }

                VBox lines = new VBox(
                        line("Total", Ui.number(Ui.taka(amount), "slot")),
                        line("Paid", Ui.number(Ui.taka(paid), "slot")),
                        line("Due date", Ui.number(rs.getDate("due_date").toLocalDate().format(DATE), "slot")),
                        line("Still due", dueLabel));
                VBox.setMargin(bar, new Insets(4, 0, 0, 0));
                return Ui.panel(Ui.panelHead("Invoice · " + rs.getString("semester"), tag), bar, lines);
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return Ui.panel(Ui.label("Invoice", "panel-title"),
                Ui.label("No invoice yet. It is created when you register for courses.", "hint"));
    }

    private HBox line(String key, Label value) {
        return Ui.row(new double[] {-1, 140}, Ui.label(key, "hint"), value);
    }

    private VBox makePayments() {
        VBox rows = new VBox();
        String sql = "SELECT p.paid_at, p.transaction_ref, p.method, p.amount FROM payments p "
                + "JOIN fee_invoices i ON p.invoice_id = i.invoice_id "
                + "WHERE i.student_id = ? ORDER BY p.paid_at DESC";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String ref = rs.getString("transaction_ref");
                rows.getChildren().add(Ui.row(PAY_COLS,
                        Ui.label(rs.getTimestamp("paid_at").toLocalDateTime().format(DATE), "slot"),
                        Ui.label(ref == null ? "-" : ref, "card-id"),
                        Ui.label(rs.getString("method"), "slot"),
                        Ui.number(Ui.taka(rs.getDouble("amount")), "info-value")));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        VBox card = Ui.panel(Ui.label("Payments", "panel-title"));
        if (rows.getChildren().isEmpty()) {
            card.getChildren().add(Ui.label("No payments yet. Payments recorded by the accounts office show here.", "hint"));
        } else {
            card.getChildren().addAll(
                    Ui.headRow(PAY_COLS, new String[] {"Date", "Receipt", "Method", "Amount"},
                            new boolean[] {false, false, false, true}),
                    rows);
        }
        return card;
    }
}
