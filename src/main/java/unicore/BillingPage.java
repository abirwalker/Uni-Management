package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class BillingPage {

    private static final double[] COLS = {-1, 90, 90, 90, 90, 80, 130};
    private static final double[] PAY_COLS = {110, -1, 96, 80, 90};
    private static final String[] METHODS = {"Cash", "bKash", "Nagad", "Bank"};
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy");

    private VBox root = new VBox(16);
    private Label message = new Label();
    private String filter = "All";

    private int payInvoice;
    private String payStudent;
    private String paySemester;
    private double payDue;

    public BillingPage() {
        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);
        build();
    }

    public VBox getRoot() {
        return root;
    }

    private void build() {
        root.getChildren().clear();
        if (!message.getText().isEmpty()) {
            root.getChildren().add(message);
        }
        root.getChildren().add(makeTotals());
        if (payInvoice > 0) {
            root.getChildren().add(makePaymentForm());
        }
        root.getChildren().addAll(makeInvoices(), makePayments());
    }

    private GridPane makeTotals() {
        String billed = "-";
        String collected = "-";
        String due = "-";
        int invoices = 0;
        int open = 0;
        String sql = "SELECT COUNT(*) AS n, SUM(amount) AS billed, SUM(paid_amount) AS collected, "
                + "SUM(due_amount) AS due, SUM(CASE WHEN status <> 'Paid' THEN 1 ELSE 0 END) AS open_count "
                + "FROM invoice_status_view";
        try (Connection con = Database.connect();
             ResultSet rs = con.createStatement().executeQuery(sql)) {
            if (rs.next() && rs.getInt("n") > 0) {
                invoices = rs.getInt("n");
                open = rs.getInt("open_count");
                billed = Ui.taka(rs.getDouble("billed"));
                collected = Ui.taka(rs.getDouble("collected"));
                due = Ui.taka(rs.getDouble("due"));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        GridPane cards = new GridPane();
        cards.setHgap(16);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(100.0 / 3);
            cards.getColumnConstraints().add(col);
        }
        cards.add(statCard("Billed", billed, invoices + (invoices == 1 ? " invoice" : " invoices")), 0, 0);
        cards.add(statCard("Collected", collected, "paid so far"), 1, 0);
        cards.add(statCard("Still due", due, open + " not fully paid"), 2, 0);
        return cards;
    }

    private VBox statCard(String key, String value, String note) {
        VBox card = new VBox(4, Ui.label(key, "panel-title"), Ui.label(value, "stat-value"), Ui.label(note, "hint"));
        card.getStyleClass().add("panel");
        return card;
    }

    private VBox makeInvoices() {
        ToggleGroup group = new ToggleGroup();
        HBox picker = new HBox();
        picker.getStyleClass().add("seg");
        for (String name : new String[] {"All", "Unpaid", "Partial", "Paid"}) {
            ToggleButton button = new ToggleButton(name);
            button.setToggleGroup(group);
            button.setSelected(name.equals(filter));
            picker.getChildren().add(button);
        }
        group.selectedToggleProperty().addListener((obs, oldItem, newItem) -> {
            if (newItem == null) {
                group.selectToggle(oldItem);
            } else {
                filter = ((ToggleButton) newItem).getText();
                build();
            }
        });

        VBox rows = new VBox();
        String sql = "SELECT invoice_id, student_id, full_name, semester, amount, paid_amount, due_amount, status "
                + "FROM invoice_status_view WHERE ? = 'All' OR status = ? "
                + "ORDER BY due_amount DESC, student_id";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, filter);
            ps.setString(2, filter);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                int invoiceId = rs.getInt("invoice_id");
                String studentId = rs.getString("student_id");
                String semester = rs.getString("semester");
                double due = rs.getDouble("due_amount");
                String status = rs.getString("status");

                VBox student = new VBox(3, Ui.label(rs.getString("full_name"), "info-value"),
                        Ui.label(studentId, "card-id"));
                Label dueLabel = Ui.number(Ui.taka(due), "slot");
                if (due > 0) {
                    dueLabel.getStyleClass().add("warn-text");
                }
                String tagStyle = status.equals("Paid") ? "status-tag" : status.equals("Partial") ? "warn-tag" : "danger-tag";

                HBox action = new HBox();
                action.setAlignment(Pos.CENTER_RIGHT);
                if (due > 0) {
                    Button pay = new Button("Record payment");
                    pay.getStyleClass().add("btn-small");
                    pay.setOnAction(e -> {
                        payInvoice = invoiceId;
                        payStudent = studentId;
                        paySemester = semester;
                        payDue = due;
                        message.setText("");
                        build();
                    });
                    action.getChildren().add(pay);
                }

                rows.getChildren().add(Ui.row(COLS, student, Ui.label(semester, "slot"),
                        Ui.number(Ui.taka(rs.getDouble("amount")), "slot"),
                        Ui.number(Ui.taka(rs.getDouble("paid_amount")), "slot"),
                        dueLabel, new HBox(Ui.label(status, tagStyle)), action));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        if (rows.getChildren().isEmpty()) {
            rows.getChildren().add(Ui.label("No invoices here.", "hint"));
        }

        return Ui.panel(Ui.panelHead("Invoices", picker),
                Ui.headRow(COLS, new String[] {"Student", "Semester", "Amount", "Paid", "Due", "Status", ""},
                        new boolean[] {false, false, true, true, true, false, false}),
                rows);
    }

    private VBox makePaymentForm() {
        TextField amount = new TextField();
        amount.setPromptText("Amount in taka");
        TextField reference = new TextField();
        reference.setPromptText("Optional");

        ToggleGroup methods = new ToggleGroup();
        HBox methodPicker = new HBox();
        methodPicker.getStyleClass().add("seg");
        for (String method : METHODS) {
            ToggleButton button = new ToggleButton(method);
            button.setToggleGroup(methods);
            methodPicker.getChildren().add(button);
        }
        methods.selectToggle(methods.getToggles().get(0));
        methods.selectedToggleProperty().addListener((obs, oldItem, newItem) -> {
            if (newItem == null) {
                methods.selectToggle(oldItem);
            }
        });

        Label error = Ui.label("", "error-msg");

        Button cancel = new Button("Cancel");
        cancel.getStyleClass().add("btn-ghost");
        cancel.setOnAction(e -> {
            payInvoice = 0;
            build();
        });
        Button save = new Button("Save payment");
        save.getStyleClass().add("btn");
        save.setOnAction(e -> savePayment(amount, reference,
                ((ToggleButton) methods.getSelectedToggle()).getText(), error));

        GridPane form = new GridPane();
        form.setHgap(16);
        form.setVgap(6);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(30);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(40);
        ColumnConstraints c3 = new ColumnConstraints();
        c3.setPercentWidth(30);
        form.getColumnConstraints().addAll(c1, c2, c3);
        form.add(Ui.label("Amount", "field-label"), 0, 0);
        form.add(Ui.label("Method", "field-label"), 1, 0);
        form.add(Ui.label("Reference", "field-label"), 2, 0);
        form.add(amount, 0, 1);
        form.add(methodPicker, 1, 1);
        form.add(reference, 2, 1);

        HBox buttons = new HBox(10, error, Ui.spacer(), cancel, save);
        buttons.setAlignment(Pos.CENTER_LEFT);

        VBox card = Ui.panel(Ui.panelHead("Record payment · " + payStudent + " · " + paySemester,
                Ui.label(Ui.taka(payDue) + " still due", "warn-text")), form, buttons);
        amount.requestFocus();
        return card;
    }

    private void savePayment(TextField amountField, TextField referenceField, String method, Label error) {
        amountField.getStyleClass().remove("invalid");
        referenceField.getStyleClass().remove("invalid");
        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException e) {
            amountField.getStyleClass().add("invalid");
            error.setText("Enter the amount as a number.");
            return;
        }
        if (amount <= 0) {
            amountField.getStyleClass().add("invalid");
            error.setText("Amount must be more than 0.");
            return;
        }
        if (amount > payDue) {
            amountField.getStyleClass().add("invalid");
            error.setText("Only " + Ui.taka(payDue) + " is due.");
            return;
        }
        String reference = referenceField.getText().trim();

        String sql = "INSERT INTO payments (invoice_id, amount, method, transaction_ref) VALUES (?, ?, ?, ?)";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, payInvoice);
            ps.setDouble(2, amount);
            ps.setString(3, method);
            ps.setString(4, reference.isEmpty() ? null : reference);
            ps.executeUpdate();

            PreparedStatement check = con.prepareStatement(
                    "SELECT status, due_amount FROM invoice_status_view WHERE invoice_id = ?");
            check.setInt(1, payInvoice);
            ResultSet rs = check.executeQuery();
            String status = "";
            String left = "";
            if (rs.next()) {
                status = rs.getString("status");
                left = Ui.taka(rs.getDouble("due_amount"));
            }
            message.setText("Recorded " + Ui.taka(amount) + " from " + payStudent + ". Invoice is now "
                    + status + (status.equals("Paid") ? "." : ", " + left + " still due."));
            message.getStyleClass().setAll("label", "notice", "notice-ok");
            payInvoice = 0;
            build();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                referenceField.getStyleClass().add("invalid");
                error.setText("Reference " + reference + " is already used.");
            } else {
                error.setText(e.getMessage());
            }
        }
    }

    private VBox makePayments() {
        VBox rows = new VBox();
        String sql = "SELECT p.paid_at, i.student_id, p.transaction_ref, p.method, p.amount FROM payments p "
                + "JOIN fee_invoices i ON p.invoice_id = i.invoice_id "
                + "ORDER BY p.paid_at DESC, p.payment_id DESC LIMIT 10";
        try (Connection con = Database.connect();
             ResultSet rs = con.createStatement().executeQuery(sql)) {
            while (rs.next()) {
                String ref = rs.getString("transaction_ref");
                rows.getChildren().add(Ui.row(PAY_COLS,
                        Ui.label(rs.getTimestamp("paid_at").toLocalDateTime().format(DATE), "slot"),
                        Ui.label(rs.getString("student_id"), "card-id"),
                        Ui.label(ref == null ? "-" : ref, "card-id"),
                        Ui.label(rs.getString("method"), "slot"),
                        Ui.number(Ui.taka(rs.getDouble("amount")), "info-value")));
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }

        VBox card = Ui.panel(Ui.label("Recent payments", "panel-title"));
        if (rows.getChildren().isEmpty()) {
            card.getChildren().add(Ui.label("No payments recorded yet.", "hint"));
        } else {
            card.getChildren().addAll(
                    Ui.headRow(PAY_COLS, new String[] {"Date", "Student", "Receipt", "Method", "Amount"},
                            new boolean[] {false, false, false, false, true}),
                    rows);
        }
        return card;
    }
}
