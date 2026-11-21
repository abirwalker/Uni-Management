package unicore;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class MarksPage {

    private VBox root;
    private SectionPicker picker;
    private VBox sheet = new VBox();
    private Label sectionName = Ui.label("", "hint");
    private String teacher;

    public MarksPage(int facultyId, String semester, int sectionId, String teacher) {
        this.teacher = teacher;
        picker = new SectionPicker(facultyId, semester, id -> showSection(id));
        if (picker.isEmpty()) {
            root = new VBox(Ui.panel(Ui.label("No sections this semester", "info-value")));
            return;
        }

        HBox strip = new HBox(14, picker.getBox(), Ui.spacer(), sectionName);
        strip.setAlignment(Pos.CENTER_LEFT);
        strip.getStyleClass().addAll("panel", "strip");

        root = new VBox(16, strip, sheet);
        picker.select(sectionId);
    }

    public VBox getRoot() {
        return root;
    }

    private void showSection(int sectionId) {
        sectionName.setText(picker.nameOf(sectionId));
        sheet.getChildren().setAll(new MarkSheet(sectionId, teacher).getRoot());
    }
}
