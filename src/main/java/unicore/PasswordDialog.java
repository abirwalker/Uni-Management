package unicore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import javafx.event.ActionEvent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

public class PasswordDialog {

    public static void show(Window owner, String username) {
        PasswordField current = new PasswordField();
        PasswordField fresh = new PasswordField();
        PasswordField again = new PasswordField();
        Label error = Ui.label("", "error-msg");

        VBox form = new VBox(12,
                Ui.field("Current password", current),
                Ui.field("New password", fresh),
                Ui.field("New password again", again),
                error);
        form.setPrefWidth(340);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle("Change password");
        dialog.setHeaderText(null);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getStylesheets().add(PasswordDialog.class.getResource("style.css").toExternalForm());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);

        Button save = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        save.setText("Save");
        save.getStyleClass().add("btn");
        Button cancel = (Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL);
        cancel.getStyleClass().add("btn-ghost");

        save.addEventFilter(ActionEvent.ACTION, e -> {
            current.getStyleClass().remove("invalid");
            fresh.getStyleClass().remove("invalid");
            again.getStyleClass().remove("invalid");
            if (fresh.getText().length() < 4) {
                fresh.getStyleClass().add("invalid");
                error.setText("New password needs at least 4 characters.");
                e.consume();
            } else if (!fresh.getText().equals(again.getText())) {
                again.getStyleClass().add("invalid");
                error.setText("The new passwords do not match.");
                e.consume();
            } else if (!change(username, current.getText(), fresh.getText(), error)) {
                current.getStyleClass().add("invalid");
                e.consume();
            }
        });

        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            Alert done = new Alert(Alert.AlertType.INFORMATION);
            done.initOwner(owner);
            done.setTitle("Change password");
            done.setHeaderText("Password changed");
            done.setContentText("Use the new password next time you sign in.");
            done.showAndWait();
        }
    }

    private static boolean change(String username, String oldPassword, String newPassword, Label error) {
        String sql = "UPDATE users SET password = SHA2(?, 256) WHERE username = ? AND password = SHA2(?, 256)";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setString(2, username);
            ps.setString(3, oldPassword);
            if (ps.executeUpdate() == 0) {
                error.setText("Current password is wrong.");
                return false;
            }
            return true;
        } catch (SQLException e) {
            error.setText("Could not connect to the database.");
            return false;
        }
    }
}
