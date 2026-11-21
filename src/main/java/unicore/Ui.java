package unicore;

import java.util.Locale;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class Ui {

    private static boolean dark;

    public static Label label(String text, String... styles) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styles);
        return label;
    }

    public static Label number(String text, String... styles) {
        Label label = label(text, styles);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setAlignment(Pos.CENTER_RIGHT);
        return label;
    }

    public static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        VBox.setVgrow(region, Priority.ALWAYS);
        return region;
    }

    public static VBox panel(Node... children) {
        VBox box = new VBox(14, children);
        box.getStyleClass().add("panel");
        return box;
    }

    public static HBox panelHead(String title, Node right) {
        HBox head = new HBox(12, label(title, "panel-title"), spacer());
        if (right != null) {
            head.getChildren().add(right);
        }
        head.setAlignment(Pos.CENTER_LEFT);
        return head;
    }

    public static HBox row(double[] widths, Region... cells) {
        HBox row = new HBox(16);
        for (int i = 0; i < cells.length; i++) {
            Region cell = cells[i];
            if (widths[i] < 0) {
                HBox.setHgrow(cell, Priority.ALWAYS);
                cell.setMaxWidth(Double.MAX_VALUE);
                cell.setMinWidth(0);
                cell.setPrefWidth(0);
            } else {
                cell.setMinWidth(widths[i]);
                cell.setPrefWidth(widths[i]);
                cell.setMaxWidth(widths[i]);
            }
            row.getChildren().add(cell);
        }
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("tr");
        return row;
    }

    public static HBox headRow(double[] widths, String[] titles, boolean[] right) {
        Region[] cells = new Region[titles.length];
        for (int i = 0; i < titles.length; i++) {
            cells[i] = right[i] ? number(titles[i], "th") : label(titles[i], "th");
        }
        HBox row = row(widths, cells);
        row.getStyleClass().setAll("th-row");
        return row;
    }

    public static VBox field(String text, Node input) {
        if (input instanceof Region) {
            ((Region) input).setMaxWidth(Double.MAX_VALUE);
        }
        return new VBox(6, label(text, "field-label"), input);
    }

    public static Button themeButton() {
        Button button = new Button(dark ? "Light mode" : "Dark mode");
        button.getStyleClass().add("link");
        button.setOnAction(e -> {
            String sheet = Ui.class.getResource("dark.css").toExternalForm();
            dark = !dark;
            if (dark) {
                button.getScene().getStylesheets().add(sheet);
            } else {
                button.getScene().getStylesheets().remove(sheet);
            }
            button.setText(dark ? "Light mode" : "Dark mode");
        });
        return button;
    }

    public static String taka(double amount) {
        return "৳" + String.format(Locale.US, "%,.0f", amount);
    }
}
