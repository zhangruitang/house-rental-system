package org.example.houserentalsystem.page;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.PictureView;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
public final class ChoiceDialogController {
    public record Result(boolean confirmed, Object value) {
    }
    private record Row(Object object, String key, String caption, String details) {
    }
    private String title;
    private List<?> options = List.of();
    private boolean clearAllowed;
    private List<?> matches = List.of();
    private int page = 1;
    private Stage dialog;
    private Result result = new Result(false, null);
    @FXML
    private Label heading;
    @FXML
    private TextField keywordField;
    @FXML
    private TableView<Row> choiceTable;
    @FXML
    private TableColumn<Row, String> choiceColumn0;
    @FXML
    private TableColumn<Row, String> choiceColumn1;
    @FXML
    private TableColumn<Row, String> choiceColumn2;
    @FXML
    private Label messageLabel;
    @FXML
    private Label pageInfoLabel;
    @FXML
    private TextField pageNumberField;
    @FXML
    private Button previousPageButton;
    @FXML
    private Button nextPageButton;
    @FXML
    private Button clearButton;
    @FXML
    private Button chooseButton;
    @FXML
    private Button cancelButton;
    public static Result choose(Window owner, String title, List<?> options, boolean clearAllowed) {
        PageLoader.Loaded<ChoiceDialogController> loaded =
                PageLoader.load("record-selection-dialog.fxml", controller -> {
                    ChoiceDialogController page = (ChoiceDialogController) controller;
                    page.title = title;
                    page.options = options;
                    page.matches = options;
                    page.clearAllowed = clearAllowed;
                });
        Stage stage = Dialogs.dialog(owner, title, loaded.root(), 720, 410);
        ChoiceDialogController page = loaded.controller();
        page.dialog = stage;
        page.install();
        page.show();
        return page.result;
    }
    private void install() {
        heading.setText(title);
        PictureView.visible(clearButton, clearAllowed);
        choiceColumn0.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().key()));
        choiceColumn1.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().caption()));
        choiceColumn2.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().details()));
        choiceTable.setOnKeyPressed(event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.ENTER) {
                chooseButton.fire();
                event.consume();
            }
        });
        choiceTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && event.getButton() == javafx.scene.input.MouseButton.PRIMARY) {
                for (javafx.scene.Node node = event.getTarget() instanceof javafx.scene.Node target
                        ? target : null;
                     node != null && node != choiceTable; node = node.getParent()) {
                    if (node instanceof javafx.scene.control.TableRow<?> row && !row.isEmpty()) {
                        chooseButton.fire();
                        break;
                    }
                }
            }
        });
        paint();
    }
    private void show() {
        var previousFocus = dialog.getOwner() == null || dialog.getOwner().getScene() == null
                ? null : dialog.getOwner().getScene().getFocusOwner();
        dialog.setOnShown(event -> keywordField.requestFocus());
        dialog.showAndWait();
        if (previousFocus != null && previousFocus.getScene() != null) {
            previousFocus.requestFocus();
        }
    }
    @FXML
    private void initialize() {
    }
    @FXML
    private void handleSearch() {
        String keyword = keywordField.getText().trim();
        matches = options.stream().filter(option -> (key(option) + option).contains(keyword)).toList();
        page = 1;
        paint();
    }
    @FXML
    private void handlePreviousPage() {
        page--;
        paint();
    }
    @FXML
    private void handleNextPage() {
        page++;
        paint();
    }
    @FXML
    private void handleJump() {
        try {
            page = Integer.parseInt(pageNumberField.getText().trim());
            paint();
        } catch (NumberFormatException failure) {
            messageLabel.setText("请输入有效页码");
        }
    }
    @FXML
    private void handleChoose() {
        Row row = choiceTable.getSelectionModel().getSelectedItem();
        if (row != null) {
            result = new Result(true, row.object());
            dialog.close();
        }
    }
    @FXML
    private void handleClear() {
        result = new Result(true, null);
        dialog.close();
    }
    @FXML
    private void handleCancel() {
        dialog.close();
    }
    private void paint() {
        int max = Math.max(1, (matches.size() + 5) / 6);
        page = Math.clamp(page, 1, max);
        List<Row> rows = new ArrayList<>();
        for (Object option : matches.subList((page - 1) * 6, Math.min(page * 6, matches.size()))) {
            String details = switch (option) {
                case Account account -> account.getRole() + " · " + Objects.toString(account.getPhone(), "")
                        + " · " + Objects.toString(account.getStaffNo(), "");
                case Company company -> company.getLegalName() + " · " + company.getPhone();
                default -> "";
            };
            rows.add(new Row(option, key(option), option.toString(), details));
        }
        choiceTable.getItems().setAll(rows);
        if (!rows.isEmpty()) {
            choiceTable.getSelectionModel().selectFirst();
        }
        chooseButton.setDisable(rows.isEmpty());
        pageInfoLabel.setText("第 " + page + " / " + max + " 页 · 共 " + matches.size() + " 条");
        previousPageButton.setDisable(page <= 1);
        nextPageButton.setDisable(page >= max);
    }
    private static String key(Object object) {
        return switch (object) {
            case Account account -> "" + account.getAccountId();
            case Company company -> company.getCompanyNo();
            default -> Objects.toString(object, "");
        };
    }
}
