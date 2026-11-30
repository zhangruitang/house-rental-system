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

/** 房东“我的房产”。 */
public class LandlordPropertyController implements PageController, Refreshable {

    @FXML
    private TextField keywordField;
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
    private TableColumn<Property, ?> agentCol;
    @FXML
    private TableColumn<Property, ?> statusCol;
    @FXML
    private TableColumn<Property, ?> pendingCol;
    @FXML
    private Label pageLabel;
    @FXML
    private Button detailButton;
    @FXML
    private Button applicationsButton;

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
        Ui.text(agentCol, property -> {
            Account agent = AppContext.store().accountById(property.getAgentId());
            return agent == null ? "—" : agent.displayName();
        });
        Ui.text(statusCol, property -> occupied(property) ? "在租" : "空置");
        Ui.text(pendingCol, property -> pendingCount(property) + " 条");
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
        applicationsButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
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
    private void onApplications() {
        Property selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一套房产");
            return;
        }
        main.showLandlordApplicationsFor(selected.getUnitNo());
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
        String kind = kindBox.getSelectionModel().getSelectedItem();
        int ownerId = AppContext.user().getAccountId();
        List<Property> filtered = AppContext.store().properties().stream()
                .filter(property -> property.getOwnerId() == ownerId)
                .filter(property -> keyword.isEmpty()
                        || (property.getUnitNo() + property.getLocation()).contains(keyword))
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

    private long pendingCount(Property property) {
        return AppContext.store().applications().stream()
                .filter(a -> a.getUnitNo().equals(property.getUnitNo())
                        && a.getProgress() == Progress.PENDING)
                .count();
    }
}