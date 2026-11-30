package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.util.Pager;
import org.example.houserentalsystem.util.TimeUtil;
import org.example.houserentalsystem.util.Ui;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 房东申请列表：按房产、状态、申请时间筛选，可同意或拒绝。 */
public class LandlordApplicationController implements PageController, Refreshable {

    @FXML
    private ComboBox<Property> propertyBox;
    @FXML
    private ComboBox<String> progressBox;
    @FXML
    private DatePicker startPicker;
    @FXML
    private DatePicker endPicker;
    @FXML
    private TableView<Application> table;
    @FXML
    private TableColumn<Application, ?> appIdCol;
    @FXML
    private TableColumn<Application, ?> propertyCol;
    @FXML
    private TableColumn<Application, ?> tenantCol;
    @FXML
    private TableColumn<Application, ?> startCol;
    @FXML
    private TableColumn<Application, ?> endCol;
    @FXML
    private TableColumn<Application, ?> quoteCol;
    @FXML
    private TableColumn<Application, ?> appliedCol;
    @FXML
    private TableColumn<Application, ?> progressCol;
    @FXML
    private Label pageLabel;
    @FXML
    private Button detailButton;
    @FXML
    private Button approveButton;
    @FXML
    private Button rejectButton;

    private MainController main;
    private final Pager<Application> pager = new Pager<>(10);

    @FXML
    public void initialize() {
        progressBox.getItems().setAll("全部", "待审核", "已通过待成交", "已拒绝", "已成交");
        progressBox.getSelectionModel().selectFirst();
        Ui.text(appIdCol, a -> String.valueOf(a.getAppId()));
        Ui.text(propertyCol, a -> {
            Property property = AppContext.store().property(a.getUnitNo());
            return a.getUnitNo() + " " + (property == null ? "" : property.getLocation());
        });
        Ui.text(tenantCol, a -> {
            Account tenant = AppContext.store().accountById(a.getTenantId());
            return tenant == null ? "—" : tenant.displayName();
        });
        Ui.text(startCol, a -> TimeUtil.date(a.getStartOn()));
        Ui.text(endCol, a -> TimeUtil.date(a.getEndOn()));
        Ui.text(quoteCol, a -> TimeUtil.moneyPerMonth(a.getQuotedRent()));
        Ui.text(appliedCol, a -> TimeUtil.dateTime(a.getAppliedAt()));
        Ui.text(progressCol, a -> a.getProgress().getLabel());
        table.setRowFactory(view -> {
            javafx.scene.control.TableRow<Application> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    main.openApplicationDetail(row.getItem().getAppId());
                }
            });
            return row;
        });
        table.getSelectionModel().selectedItemProperty().addListener((observable, old, selected) ->
                updateButtons(selected));
        updateButtons(null);
    }

    @Override
    public void init(MainController main) {
        this.main = main;
        refresh();
    }

    @Override
    public void refresh() {
        List<Property> own = AppContext.store().properties().stream()
                .filter(p -> p.getOwnerId() == AppContext.user().getAccountId())
                .sorted(Comparator.comparing(Property::getUnitNo))
                .toList();
        Property selected = propertyBox.getSelectionModel().getSelectedItem();
        propertyBox.getItems().setAll(new ArrayList<>(own));
        propertyBox.getSelectionModel().select(selected != null && own.contains(selected) ? selected : null);
        applyFilters();
    }

    /** 从“我的房产”跳转时，自动筛选该房产。 */
    public void filterByProperty(String unitNo) {
        Property property = AppContext.store().property(unitNo);
        if (property != null) {
            propertyBox.getItems().stream()
                    .filter(p -> p.getUnitNo().equals(unitNo)).findFirst()
                    .ifPresent(p -> propertyBox.getSelectionModel().select(p));
        }
        pager.first();
        applyFilters();
    }

    @FXML
    private void onSearch() {
        pager.first();
        applyFilters();
    }

    @FXML
    private void onReset() {
        propertyBox.getSelectionModel().clearSelection();
        progressBox.getSelectionModel().selectFirst();
        startPicker.setValue(null);
        endPicker.setValue(null);
        pager.first();
        applyFilters();
    }

    @FXML
    private void onDetail() {
        Application selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一条申请");
            return;
        }
        main.openApplicationDetail(selected.getAppId());
    }

    @FXML
    private void onApprove() {
        review(true);
    }

    @FXML
    private void onReject() {
        review(false);
    }

    private void review(boolean approve) {
        Application selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一条待审核申请");
            return;
        }
        String action = approve ? "同意" : "拒绝";
        if (!Ui.confirm(main.window(), "确认" + action + "申请 " + selected.getAppId() + "？审核操作不能撤销。")) {
            return;
        }
        try {
            AppContext.store().reviewApplication(AppContext.user().getAccountId(), selected.getAppId(), approve);
            main.status(action + "申请 " + selected.getAppId() + " 成功");
            refresh();
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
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
        Property property = propertyBox.getSelectionModel().getSelectedItem();
        String progressText = progressBox.getSelectionModel().getSelectedItem();
        LocalDate start = startPicker.getValue();
        LocalDate end = endPicker.getValue();
        List<Application> all = AppContext.store().applicationsOfLandlord(AppContext.user().getAccountId());
        List<Application> filtered = all.stream()
                .filter(a -> property == null || a.getUnitNo().equals(property.getUnitNo()))
                .filter(a -> progressText == null || "全部".equals(progressText)
                        || a.getProgress().getLabel().equals(progressText))
                .filter(a -> {
                    if (a.getAppliedAt() == null) {
                        return start == null && end == null;
                    }
                    LocalDate applied = a.getAppliedAt().atZone(TimeUtil.UTC)
                            .withZoneSameInstant(TimeUtil.BUSINESS_ZONE).toLocalDate();
                    return (start == null || !applied.isBefore(start))
                            && (end == null || !applied.isAfter(end));
                })
                .sorted(Comparator.comparing(Application::getAppliedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        pager.setData(filtered);
        showPage();
    }

    private void showPage() {
        table.getItems().setAll(pager.pageItems());
        pageLabel.setText(pager.label("条"));
        table.getSelectionModel().clearSelection();
        updateButtons(null);
    }

    private void updateButtons(Application selected) {
        boolean pending = selected != null && selected.getProgress() == Progress.PENDING;
        boolean none = selected == null;
        detailButton.setDisable(none);
        approveButton.setDisable(!pending);
        rejectButton.setDisable(!pending);
    }
}