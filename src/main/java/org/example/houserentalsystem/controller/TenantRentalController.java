package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.util.TimeUtil;
import org.example.houserentalsystem.util.Ui;

import java.time.LocalDate;
import java.util.List;

/** 租客“我的租房”：申请中 / 已成交 / 已拒绝 三页签。 */
public class TenantRentalController implements PageController, Refreshable {

    @FXML
    private TextField keywordField;
    @FXML
    private DatePicker startPicker;
    @FXML
    private DatePicker endPicker;
    @FXML
    private TabPane tabs;
    @FXML
    private Tab activeTab;
    @FXML
    private Tab leasedTab;
    @FXML
    private Tab rejectedTab;
    @FXML
    private TableView<Application> activeTable;
    @FXML
    private TableView<Application> leasedTable;
    @FXML
    private TableView<Application> rejectedTable;

    @FXML
    private TableColumn<Application, ?> activeAppIdCol;
    @FXML
    private TableColumn<Application, ?> activePropertyCol;
    @FXML
    private TableColumn<Application, ?> activePeriodCol;
    @FXML
    private TableColumn<Application, ?> activeQuoteCol;
    @FXML
    private TableColumn<Application, ?> activeAppliedCol;
    @FXML
    private TableColumn<Application, ?> activeStageCol;

    @FXML
    private TableColumn<Application, ?> leasedAppIdCol;
    @FXML
    private TableColumn<Application, ?> leasedPropertyCol;
    @FXML
    private TableColumn<Application, ?> leasedPeriodCol;
    @FXML
    private TableColumn<Application, ?> leasedDealCol;
    @FXML
    private TableColumn<Application, ?> leasedRecordedCol;
    @FXML
    private TableColumn<Application, ?> leasedStageCol;

    @FXML
    private TableColumn<Application, ?> rejectedAppIdCol;
    @FXML
    private TableColumn<Application, ?> rejectedPropertyCol;
    @FXML
    private TableColumn<Application, ?> rejectedPeriodCol;
    @FXML
    private TableColumn<Application, ?> rejectedAppliedCol;
    @FXML
    private TableColumn<Application, ?> rejectedReviewCol;
    @FXML
    private TableColumn<Application, ?> rejectedResultCol;

    @FXML
    private Button detailButton;

    private MainController main;

    @FXML
    public void initialize() {
        Ui.text(activeAppIdCol, a -> String.valueOf(a.getAppId()));
        Ui.text(activePropertyCol, this::propertyText);
        Ui.text(activePeriodCol, a -> TimeUtil.date(a.getStartOn()) + " 至 " + TimeUtil.date(a.getEndOn()));
        Ui.text(activeQuoteCol, a -> TimeUtil.moneyPerMonth(a.getQuotedRent()));
        Ui.text(activeAppliedCol, a -> TimeUtil.dateTime(a.getAppliedAt()));
        Ui.text(activeStageCol, a -> a.getProgress().getLabel());

        Ui.text(leasedAppIdCol, a -> String.valueOf(a.getAppId()));
        Ui.text(leasedPropertyCol, this::propertyText);
        Ui.text(leasedPeriodCol, a -> TimeUtil.date(a.getStartOn()) + " 至 " + TimeUtil.date(a.getEndOn()));
        Ui.text(leasedDealCol, a -> TimeUtil.moneyPerMonth(a.getDealRent()));
        Ui.text(leasedRecordedCol, a -> TimeUtil.dateTime(a.getRecordedAt()));
        Ui.text(leasedStageCol, this::leaseStage);

        Ui.text(rejectedAppIdCol, a -> String.valueOf(a.getAppId()));
        Ui.text(rejectedPropertyCol, this::propertyText);
        Ui.text(rejectedPeriodCol, a -> TimeUtil.date(a.getStartOn()) + " 至 " + TimeUtil.date(a.getEndOn()));
        Ui.text(rejectedAppliedCol, a -> TimeUtil.dateTime(a.getAppliedAt()));
        Ui.text(rejectedReviewCol, a -> TimeUtil.dateTime(a.getReviewAt()));
        Ui.text(rejectedResultCol, a -> "未通过");

        for (TableView<Application> table : List.of(activeTable, leasedTable, rejectedTable)) {
            table.setRowFactory(view -> {
                javafx.scene.control.TableRow<Application> row = new javafx.scene.control.TableRow<>();
                row.setOnMouseClicked(event -> {
                    if (event.getClickCount() == 2 && !row.isEmpty()) {
                        main.openApplicationDetail(row.getItem().getAppId());
                    }
                });
                return row;
            });
        }
        detailButton.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> selected() == null,
                activeTable.getSelectionModel().selectedItemProperty(),
                leasedTable.getSelectionModel().selectedItemProperty(),
                rejectedTable.getSelectionModel().selectedItemProperty()));
    }

    @Override
    public void init(MainController main) {
        this.main = main;
        refresh();
    }

    @Override
    public void refresh() {
        Account user = AppContext.user();
        List<Application> all = AppContext.store().applicationsOfTenant(user.getAccountId());
        String keyword = keywordField.getText() == null ? "" : keywordField.getText().trim();
        LocalDate start = startPicker.getValue();
        LocalDate end = endPicker.getValue();
        List<Application> filtered = all.stream()
                .filter(a -> keyword.isEmpty() || (a.getUnitNo() + propertyText(a)).contains(keyword))
                .filter(a -> {
                    if (a.getAppliedAt() == null) {
                        return start == null && end == null;
                    }
                    LocalDate applied = a.getAppliedAt().atZone(TimeUtil.UTC)
                            .withZoneSameInstant(TimeUtil.BUSINESS_ZONE).toLocalDate();
                    return (start == null || !applied.isBefore(start))
                            && (end == null || !applied.isAfter(end));
                })
                .toList();

        List<Application> active = filtered.stream()
                .filter(a -> a.getProgress() == Progress.PENDING || a.getProgress() == Progress.APPROVED)
                .toList();
        List<Application> leased = filtered.stream()
                .filter(a -> a.getProgress() == Progress.LEASED).toList();
        List<Application> rejected = filtered.stream()
                .filter(a -> a.getProgress() == Progress.REJECTED).toList();

        activeTable.getItems().setAll(active);
        leasedTable.getItems().setAll(leased);
        rejectedTable.getItems().setAll(rejected);

        activeTab.setText("申请中（" + active.size() + "）");
        leasedTab.setText("已成交（" + leased.size() + "）");
        rejectedTab.setText("已拒绝（" + rejected.size() + "）");
        main.status("我的租房：申请中 " + active.size() + " 条，已成交 " + leased.size()
                + " 条，已拒绝 " + rejected.size() + " 条");
    }

    @FXML
    private void onSearch() {
        if (startPicker.getValue() != null && endPicker.getValue() != null
                && startPicker.getValue().isAfter(endPicker.getValue())) {
            Ui.warn(main.window(), "申请时间的起始日期不能晚于结束日期");
            return;
        }
        refresh();
    }

    @FXML
    private void onReset() {
        keywordField.clear();
        startPicker.setValue(null);
        endPicker.setValue(null);
        refresh();
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    @FXML
    private void onDetail() {
        Application selected = selected();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一条申请");
            return;
        }
        main.openApplicationDetail(selected.getAppId());
    }

    private Application selected() {
        Tab tab = tabs.getSelectionModel().getSelectedItem();
        if (tab == activeTab) {
            return activeTable.getSelectionModel().getSelectedItem();
        }
        if (tab == leasedTab) {
            return leasedTable.getSelectionModel().getSelectedItem();
        }
        return rejectedTable.getSelectionModel().getSelectedItem();
    }

    private String propertyText(Application application) {
        Property property = AppContext.store().property(application.getUnitNo());
        return application.getUnitNo() + " " + (property == null ? "" : property.getLocation());
    }

    private String leaseStage(Application application) {
        LocalDate today = TimeUtil.today();
        if (application.getEndOn() != null && !application.getEndOn().isAfter(today)) {
            return "租期已结束";
        }
        if (application.getStartOn() != null && application.getStartOn().isAfter(today)) {
            return "等待起租";
        }
        return "正在租住";
    }
}