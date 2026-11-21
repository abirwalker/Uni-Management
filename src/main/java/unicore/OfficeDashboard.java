package unicore;

import java.sql.Connection;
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

public class OfficeDashboard {

    private BorderPane root;
    private String username;
    private Label title;
    private Label subtitle;
    private ScrollPane page;

    public OfficeDashboard(String username) {
        this.username = username;

        root = new BorderPane();
        root.getStyleClass().add("wash");
        root.setPadding(new Insets(16));
        root.setLeft(makeSidebar());
        root.setCenter(makeMain());
        showPage("Students");
    }

    public Parent getRoot() {
        return root;
    }

    public static String currentSemester() {
        try (Connection con = Database.connect();
             ResultSet rs = con.createStatement()
                     .executeQuery("SELECT semester FROM sections ORDER BY section_id DESC LIMIT 1")) {
            if (rs.next()) {
                return rs.getString("semester");
            }
        } catch (SQLException e) {
            System.out.println(e.getMessage());
        }
        return "";
    }

    private VBox makeSidebar() {
        Label roleTag = Ui.label("Office", "role-tag");
        HBox.setMargin(roleTag, new Insets(0, 0, 0, 10));
        HBox brand = new HBox(Ui.label("Uni", "side-brand"), Ui.label("Core", "side-brand", "brand-core"), roleTag);
        brand.setAlignment(Pos.CENTER_LEFT);

        ToggleGroup navGroup = new ToggleGroup();
        VBox nav = new VBox(4,
                navButton("Students", navGroup, true),
                navButton("Sections", navGroup, false),
                navButton("Fees", navGroup, false));
        navGroup.selectedToggleProperty().addListener((obs, oldItem, newItem) -> {
            if (newItem == null) {
                navGroup.selectToggle(oldItem);
            } else {
                showPage(((ToggleButton) newItem).getText());
            }
        });

        Label avatar = Ui.label("OF", "avatar");
        HBox who = new HBox(10, avatar, new VBox(2, Ui.label("Office account", "who-name"), Ui.label(username, "hint")));
        who.setAlignment(Pos.CENTER_LEFT);

        Button signOut = new Button("Sign out");
        signOut.getStyleClass().add("btn-ghost");
        signOut.setMaxWidth(Double.MAX_VALUE);
        signOut.setOnAction(e -> root.getScene().setRoot(new LoginView().getRoot()));

        Button password = new Button("Password");
        password.getStyleClass().add("btn-ghost");
        password.setMaxWidth(Double.MAX_VALUE);
        password.setOnAction(e -> PasswordDialog.show(root.getScene().getWindow(), username));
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
        String semester = currentSemester();
        title.setText(pageName);
        VBox content;
        if (pageName.equals("Sections")) {
            subtitle.setText(semester + " · all sections and seats");
            content = new SectionListPage(semester).getRoot();
        } else if (pageName.equals("Fees")) {
            subtitle.setText("Invoices and payments");
            content = new BillingPage().getRoot();
        } else {
            subtitle.setText("Search by ID or name");
            content = new StudentListPage().getRoot();
        }
        content.setPadding(new Insets(0, 18, 20, 0));
        page.setContent(content);
        page.setVvalue(0);
    }
}
