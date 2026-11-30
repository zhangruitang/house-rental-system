package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.PropertyKind;
import org.example.houserentalsystem.util.Pager;
import org.example.houserentalsystem.util.TimeUtil;
import org.example.houserentalsystem.util.Ui;

import java.util.Comparator;
import java.util.List;

/** 中介“受托房产”。 */
public class AgentPropertyController implements PageController, Refreshable {

    @FXML
    private TextField keywordField;
    @FXML
    private TextField ownerField;
    @FXML
    private ComboBox<String> kindBox;
    @FXML
    private TableView<Property> table;
    @FXML
    private TableColumn<Property, ?> unitNoCol;
    @FXML
    private TableColumn<Property, ?> locationCol;
    @FXML
    private TableColumn<Property, ?> kindCol;
    @FXML
    private TableColumn<Property, ?> layoutCol;
    @FXML
    private TableColumn<Property, ?> areaCol;
    @FXML
    private TableColumn<Property, ?> rentCol;
    @FXML
    private TableColumn<Property, ?> ownerCol;
    @FXML
    private TableColumn<Property, ?> statusCol;
    @FXML
    private TableColumn<Property, ?> pendingCol;
    @FXML
    private Label pageLabel;
    @FXML
    private Button detailButton;
    @FXML
    private Button dealButton;

    private MainController main;
    private final Pager<Property> pager = new Pager<>(10);

    @FXML
    public void initialize() {
        kindBox.getItems().setAll("不限", "住宅", "公寓", "商业用地");
        kindBox.getSelectionModel().selectFirst();
        Ui.text(unitNoCol, Property::getUnitNo);
        Ui.text(locationCol, Property::getLocation);
        Ui.text(kindCol, property -> property.getKind().getLabel());
        Ui.text(layoutCol, Property::getLayoutName);
        Ui.text(areaCol, property -> TimeUtil.area(property.getAreaM2()));
        Ui.text(rentCol, property -> TimeUtil.moneyPerMonth(property.getAskRent()));
        Ui.text(ownerCol, property -> {
            Account owner = AppContext.store().accountById(property.getOwnerId());
            return owner == null ? "—" : owner.displayName();
        });
        Ui.text(statusCol, property -> occupied(property) ? "在租" : "空置");
        Ui.text(pendingCol, property -> approvedCount(property) + " 条");
        table.setRowFactory(view -> {
            javafx.scene.control.TableRow<Property> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    main.openPropertyDetail(row.getItem().getUnitNo());
                }
            });
            return row;
        });
        detailButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        dealButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
    }

    @Override
    public void init(MainController main) {
        this.main = main;
        refresh();
    }

    @Override
    public void refresh() {
        applyFilters();
    }

    @FXML
    private void onSearch() {
        pager.first();
        applyFilters();
    }

    @FXML
    private void onReset() {
        keywordField.clear();
        ownerField.clear();
        kindBox.getSelectionModel().selectFirst();
        pager.first();
        applyFilters();
    }

    @FXML
    private void onDetail() {
        Property selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一套房产");
            return;
        }
        main.openPropertyDetail(selected.getUnitNo());
    }

    @FXML
    private void onDeal() {
        Property selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一套房产");
            return;
        }
        Application approved = AppContext.store().applications().stream()
                .filter(a -> a.getUnitNo().equals(selected.getUnitNo())
                        && a.getProgress() == Progress.APPROVED)
                .findFirst().orElse(null);
        if (approved == null) {
            Ui.info(main.window(), "该房产暂无已通过待成交的申请");
            return;
        }
        main.openApplicationDetail(approved.getAppId());
    }

    @FXML
    private void onPrev() {
        pager.previous();
        showPage();
    }

    @FXML
    private void onNext() {
        pager.next();
        showPage();
    }

    private void applyFilters() {
        String keyword = keywordField.getText() == null ? "" : keywordField.getText().trim();
        String ownerName = ownerField.getText() == null ? "" : ownerField.getText().trim();
        String kind = kindBox.getSelectionModel().getSelectedItem();
        int agentId = AppContext.user().getAccountId();
        List<Property> filtered = AppContext.store().properties().stream()
                .filter(property -> property.getAgentId() == agentId)
                .filter(property -> keyword.isEmpty()
                        || (property.getUnitNo() + property.getLocation()).contains(keyword))
                .filter(property -> {
                    if (ownerName.isEmpty()) {
                        return true;
                    }
                    Account owner = AppContext.store().accountById(property.getOwnerId());
                    return owner != null && owner.displayName().contains(ownerName);
                })
                .filter(property -> kind == null || "不限".equals(kind)
                        || property.getKind() == PropertyKind.ofLabel(kind))
                .sorted(Comparator.comparing(Property::getUnitNo))
                .toList();
        pager.setData(filtered);
        showPage();
    }

    private void showPage() {
        table.getItems().setAll(pager.pageItems());
        pageLabel.setText(pager.label("套"));
        table.getSelectionModel().clearSelection();
    }

    private boolean occupied(Property property) {
        return AppContext.store().applications().stream()
                .anyMatch(a -> a.getUnitNo().equals(property.getUnitNo())
                        && a.isActiveLease(TimeUtil.today()));
    }

    private long approvedCount(Property property) {
        return AppContext.store().applications().stream()
                .filter(a -> a.getUnitNo().equals(property.getUnitNo())
                        && a.getProgress() == Progress.APPROVED)
                .count();
    }
}