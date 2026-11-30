package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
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
import org.example.houserentalsystem.util.XlsExporter;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 中介成交登记：待成交与经办历史两个页签。 */
public class AgentDealController implements PageController, Refreshable {

    @FXML
    private TextField keywordField;
    @FXML
    private TextField tenantField;
    @FXML
    private DatePicker startPicker;
    @FXML
    private DatePicker endPicker;
    @FXML
    private TabPane tabs;
    @FXML
    private Tab pendingTab;
    @FXML
    private Tab historyTab;
    @FXML
    private TableView<Application> pendingTable;
    @FXML
    private TableView<Application> historyTable;
    @FXML
    private TableColumn<Application, ?> pendingAppIdCol;
    @FXML
    private TableColumn<Application, ?> pendingPropertyCol;
    @FXML
    private TableColumn<Application, ?> pendingOwnerCol;
    @FXML
    private TableColumn<Application, ?> pendingTenantCol;
    @FXML
    private TableColumn<Application, ?> pendingPeriodCol;
    @FXML
    private TableColumn<Application, ?> pendingQuoteCol;
    @FXML
    private TableColumn<Application, ?> pendingReviewCol;
    @FXML
    private TableColumn<Application, ?> historyAppIdCol;
    @FXML
    private TableColumn<Application, ?> historyPropertyCol;
    @FXML
    private TableColumn<Application, ?> historyTenantCol;
    @FXML
    private TableColumn<Application, ?> historyPeriodCol;
    @FXML
    private TableColumn<Application, ?> historyDealCol;
    @FXML
    private TableColumn<Application, ?> historyRecordedCol;
    @FXML
    private Label countLabel;
    @FXML
    private Button dealButton;
    @FXML
    private Button detailButton;

    private MainController main;
    private List<Application> filtered = List.of();

    @FXML
    public void initialize() {
        Ui.text(pendingAppIdCol, a -> String.valueOf(a.getAppId()));
        Ui.text(pendingPropertyCol, this::propertyText);
        Ui.text(pendingOwnerCol, a -> {
            Property property = AppContext.store().property(a.getUnitNo());
            Account owner = property == null ? null : AppContext.store().accountById(property.getOwnerId());
            return owner == null ? "—" : owner.displayName();
        });
        Ui.text(pendingTenantCol, a -> tenantName(a));
        Ui.text(pendingPeriodCol, a -> TimeUtil.date(a.getStartOn()) + " 至 " + TimeUtil.date(a.getEndOn()));
        Ui.text(pendingQuoteCol, a -> TimeUtil.moneyPerMonth(a.getQuotedRent()));
        Ui.text(pendingReviewCol, a -> TimeUtil.dateTime(a.getReviewAt()));

        Ui.text(historyAppIdCol, a -> String.valueOf(a.getAppId()));
        Ui.text(historyPropertyCol, this::propertyText);
        Ui.text(historyTenantCol, a -> tenantName(a));
        Ui.text(historyPeriodCol, a -> TimeUtil.date(a.getStartOn()) + " 至 " + TimeUtil.date(a.getEndOn()));
        Ui.text(historyDealCol, a -> TimeUtil.moneyPerMonth(a.getDealRent()));
        Ui.text(historyRecordedCol, a -> TimeUtil.dateTime(a.getRecordedAt()));

        for (TableView<Application> table : List.of(pendingTable, historyTable)) {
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
        pendingTable.getSelectionModel().selectedItemProperty().addListener((observable, old, selected) ->
                dealButton.setDisable(selected == null));
        historyTable.getSelectionModel().selectedItemProperty().addListener((observable, old, selected) ->
                detailButton.setDisable(selected == null));
        dealButton.setDisable(true);
        detailButton.setDisable(true);
    }

    @Override
    public void init(MainController main) {
        this.main = main;
        refresh();
    }

    @Override
    public void refresh() {
        int agentId = AppContext.user().getAccountId();
        List<Application> all = AppContext.store().applicationsOfAgent(agentId);
        String keyword = keywordField.getText() == null ? "" : keywordField.getText().trim();
        String tenant = tenantField.getText() == null ? "" : tenantField.getText().trim();
        LocalDate start = startPicker.getValue();
        LocalDate end = endPicker.getValue();

        List<Application> filtered = all.stream()
                .filter(a -> keyword.isEmpty() || (a.getUnitNo() + propertyText(a)).contains(keyword))
                .filter(a -> tenant.isEmpty() || tenantName(a).contains(tenant))
                .filter(a -> (start == null || !a.getStartOn().isBefore(start))
                        && (end == null || !a.getStartOn().isAfter(end)))
                .toList();
        this.filtered = filtered;
        List<Application> pending = filtered.stream()
                .filter(a -> a.getProgress() == Progress.APPROVED).toList();
        List<Application> history = filtered.stream()
                .filter(a -> a.getProgress() == Progress.LEASED
                        && Integer.valueOf(agentId).equals(a.getRecordedBy())).toList();

        pendingTable.getItems().setAll(pending);
        historyTable.getItems().setAll(history);
        pendingTab.setText("待成交（" + pending.size() + "）");
        historyTab.setText("我的经办历史（" + history.size() + "）");
        countLabel.setText("待登记 " + pending.size() + " 条 · 已经办 " + history.size() + " 条");
        pendingTable.getSelectionModel().clearSelection();
        historyTable.getSelectionModel().clearSelection();
    }

    @FXML
    private void onSearch() {
        if (startPicker.getValue() != null && endPicker.getValue() != null
                && startPicker.getValue().isAfter(endPicker.getValue())) {
            Ui.warn(main.window(), "起租日范围的起始日期不能晚于结束日期");
            return;
        }
        refresh();
    }

    @FXML
    private void onReset() {
        keywordField.clear();
        tenantField.clear();
        startPicker.setValue(null);
        endPicker.setValue(null);
        refresh();
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    @FXML
    private void onDeal() {
        Application selected = pendingTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先在“待成交”页签选择一条申请");
            return;
        }
        main.openApplicationDetail(selected.getAppId());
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

    @FXML
    private void onExport() {
        try {
            List<String> headers = List.of("申请号", "房源", "房东", "租客", "起租日", "退租日",
                    "申请月租(元)", "当前状态", "成交月租(元)", "登记时间");
            List<List<Object>> rows = new ArrayList<>();
            for (Application application : filtered) {
                Property property = AppContext.store().property(application.getUnitNo());
                Account owner = property == null ? null
                        : AppContext.store().accountById(property.getOwnerId());
                rows.add(List.of(String.valueOf(application.getAppId()),
                        application.getUnitNo() + " " + (property == null ? "" : property.getLocation()),
                        owner == null ? "" : owner.displayName(),
                        tenantName(application),
                        TimeUtil.date(application.getStartOn()),
                        TimeUtil.date(application.getEndOn()),
                        application.getQuotedRent(),
                        application.getProgress().getLabel(),
                        application.getDealRent() == null ? "" : application.getDealRent(),
                        TimeUtil.dateTime(application.getRecordedAt())));
            }
            XlsExporter.export(main.window(), "成交登记信息.xls", "成交登记", headers, rows);
            main.status("已导出 " + rows.size() + " 条成交登记信息");
        } catch (IOException ex) {
            Ui.error(main.window(), "导出失败：" + ex.getMessage());
        }
    }

    private Application selected() {
        Tab tab = tabs.getSelectionModel().getSelectedItem();
        if (tab == pendingTab) {
            return pendingTable.getSelectionModel().getSelectedItem();
        }
        return historyTable.getSelectionModel().getSelectedItem();
    }

    private String propertyText(Application application) {
        Property property = AppContext.store().property(application.getUnitNo());
        return application.getUnitNo() + " " + (property == null ? "" : property.getLocation());
    }

    private String tenantName(Application application) {
        Account tenant = AppContext.store().accountById(application.getTenantId());
        return tenant == null ? "—" : tenant.displayName();
    }
}