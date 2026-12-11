package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.TextPager;
public final class LongTextDialogController {
    private String text = "";
    private Stage dialog;
    private TextPager pager;
    @FXML
    private Label heading;
    @FXML
    private Label fullTextLabel;
    @FXML
    private Label textPageLabel;
    @FXML
    private Button previousTextButton;
    @FXML
    private Button nextTextButton;
    @FXML
    private Button closeButton;
    public static void show(Window owner, String title, String text) {
        PageLoader.Loaded<LongTextDialogController> loaded =
                PageLoader.load("long-text-dialog.fxml", controller -> {
                    LongTextDialogController page = (LongTextDialogController) controller;
                    page.heading.setText(title);
                    page.text = text == null ? "" : text;
                });
        Stage stage = Dialogs.dialog(owner, title, loaded.root(), 760, 350);
        LongTextDialogController page = loaded.controller();
        page.dialog = stage;
        page.pager = new TextPager(page.fullTextLabel, page.textPageLabel,
                page.previousTextButton, page.nextTextButton, page.text, 8, 30, true);
        page.closeButton.setOnAction(event -> stage.close());
        stage.showAndWait();
    }
    @FXML
    private void handlePreviousText() {
        pager.previous();
    }
    @FXML
    private void handleNextText() {
        pager.next();
    }
    @FXML
    private void handleClose() {
        dialog.close();
    }
}
