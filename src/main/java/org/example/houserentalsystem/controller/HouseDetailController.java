package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.GridPane;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.util.TimeUtil;
import org.example.houserentalsystem.util.Ui;
import org.example.houserentalsystem.util.Validators;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** 房源详情：按角色展示资料、记录与可用操作。 */
public class HouseDetailController {

    @FXML
    private Label titleLabel;
    @FXML
    private Label unitNoValue;
    @FXML
    private Label kindValue;
    @FXML
    private Label locationValue;
    @FXML
    private Label layoutValue;
    @FXML
    private Label areaValue;
    @FXML
    private Label rentValue;
    @FXML
    private Label statusValue;
    @FXML
    private Label ownerValue;
    @FXML
    private Label agentValue;
    @FXML
    private Label companyValue;
    @FXML
    private Button applyButton;
    @FXML
    private Button applicationsButton;
    @FXML
    private Button editButton;
    @FXML
    private Button deleteButton;
    @FXML
    private TableView<Application> historyTable;
    @FXML
    private TableColumn<Application, ?> historyAppIdCol;
    @FXML
    private TableColumn<Application, ?> historyTenantCol;
    @FXML
    private TableColumn<Application, ?> historyPhoneCol;
    @FXML
    private TableColumn<Application, ?> historyPeriodCol;
    @FXML
    private TableColumn<Application, ?> historyRentCol;
    @FXML
    private TableColumn<Application, ?> historyProgressCol;

    private MainController main;
    private javafx.scene.control.Tab tab;
    private Property property;

    @FXML
    public void initialize() {
        Ui.text(historyAppIdCol, a -> String.valueOf(a.getAppId()));
        Ui.text(historyTenantCol, a -> {
            Account tenant = AppContext.store().accountById(a.getTenantId());
            return tenant == null ? "—" : tenant.displayName();
        });
        Ui.text(historyPhoneCol, a -> {
            Account tenant = AppContext.store().accountById(a.getTenantId());
            return tenant == null ? "—" : tenant.getPhone();
        });
        Ui.text(historyPeriodCol, a -> TimeUtil.date(a.getStartOn()) + " 至 " + TimeUtil.date(a.getEndOn()));
        Ui.text(historyRentCol, a -> a.getProgress() == Progress.LEASED
                ? TimeUtil.moneyPerMonth(a.getDealRent())
                : TimeUtil.moneyPerMonth(a.getQuotedRent()));
        Ui.text(historyProgressCol, a -> a.getProgress().getLabel());
        historyTable.setRowFactory(view -> {
            javafx.scene.control.TableRow<Application> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    main.openApplicationDetail(row.getItem().getAppId());
                }
            });
            return row;
        });
    }

    public void init(MainController main, String unitNo, javafx.scene.control.Tab tab) {
        this.main = main;
        this.tab = tab;
        this.property = AppContext.store().property(unitNo);
        if (property == null) {
            Ui.warn(main.window(), "房源不存在");
            main.closeTab(tab);
            return;
        }
        Account user = AppContext.user();
        if (user.getRole() == org.example.houserentalsystem.model.Role.LANDLORD
                && property.getOwnerId() != user.getAccountId()) {
            Ui.warn(main.window(), "只能查看本人房产");
            main.closeTab(tab);
            return;
        }
        if (user.getRole() == org.example.houserentalsystem.model.Role.AGENT
                && property.getAgentId() != user.getAccountId()) {
            Ui.warn(main.window(), "只能查看本人受托房产");
            main.closeTab(tab);
            return;
        }
        bindActions(user);
        refresh();
    }

    private void bindActions(Account user) {
        applyButton.setVisible(user.getRole() == org.example.houserentalsystem.model.Role.TENANT);
        applyButton.setManaged(applyButton.isVisible());
        applicationsButton.setVisible(user.getRole() == org.example.houserentalsystem.model.Role.LANDLORD);
        applicationsButton.setManaged(applicationsButton.isVisible());
        editButton.setVisible(user.getRole() == org.example.houserentalsystem.model.Role.ADMIN);
        editButton.setManaged(editButton.isVisible());
        deleteButton.setVisible(user.getRole() == org.example.houserentalsystem.model.Role.ADMIN);
        deleteButton.setManaged(deleteButton.isVisible());
    }

    public void refresh() {
        if (property == null) {
            return;
        }
        property = AppContext.store().property(property.getUnitNo());
        titleLabel.setText("房源详情 · " + property.getUnitNo());
        unitNoValue.setText(property.getUnitNo());
        kindValue.setText(property.getKind().getLabel());
        locationValue.setText(property.getLocation());
        layoutValue.setText(property.getLayoutName());
        areaValue.setText(TimeUtil.area(property.getAreaM2()));
        rentValue.setText(TimeUtil.moneyPerMonth(property.getAskRent()));

        List<Application> all = AppContext.store().applications().stream()
                .filter(a -> a.getUnitNo().equals(property.getUnitNo()))
                .toList();
        boolean occupied = all.stream().anyMatch(a -> a.isActiveLease(TimeUtil.today()));
        statusValue.setText(occupied ? "在租" : "空置");

        Account owner = AppContext.store().accountById(property.getOwnerId());
        Account agent = AppContext.store().accountById(property.getAgentId());
        ownerValue.setText(owner == null ? "—" : owner.displayName() + "（" + owner.getIdNo() + "）");
        agentValue.setText(agent == null ? "—" : agent.displayName() + "（" + agent.getStaffNo() + "）");
        Company company = agent == null ? null : AppContext.store().company(agent.getCompanyNo());
        companyValue.setText(company == null ? "—" : company.getCompanyName() + " / " + company.getPhone());

        Account user = AppContext.user();
        List<Application> visible = all.stream()
                .filter(a -> user.getRole() != org.example.houserentalsystem.model.Role.TENANT
                        || a.getTenantId() == user.getAccountId())
                .sorted(Comparator.comparing(Application::getAppliedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
        historyTable.getItems().setAll(visible);
    }

    @FXML
    private void onApply() {
        Account user = AppContext.user();
        if (user.getRole() != org.example.houserentalsystem.model.Role.TENANT) {
            return;
        }
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("提交租赁申请");
        dialog.initOwner(main.window());
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        DatePicker start = new DatePicker(TimeUtil.today().plusDays(1));
        DatePicker end = new DatePicker(TimeUtil.today().plusDays(365));
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label("房源"), 0, 0);
        grid.add(new Label(property.getUnitNo() + " " + property.getLocation()), 1, 0);
        grid.add(new Label("挂牌月租"), 0, 1);
        grid.add(new Label(TimeUtil.moneyPerMonth(property.getAskRent())), 1, 1);
        grid.add(new Label("起租日"), 0, 2);
        grid.add(start, 1, 2);
        grid.add(new Label("退租日"), 0, 3);
        grid.add(end, 1, 3);
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().lookupButton(ButtonType.OK).disableProperty()
                .bind(start.valueProperty().isNull().or(end.valueProperty().isNull()));
        dialog.showAndWait().filter(ButtonType.OK::equals).ifPresent(result -> {
            String error = Validators.dateRange(start.getValue(), end.getValue());
            if (error != null) {
                Ui.warn(main.window(), error);
                return;
            }
            try {
                long appId = AppContext.store().submitApplication(user.getAccountId(),
                        property.getUnitNo(), start.getValue(), end.getValue());
                Ui.info(main.window(), "申请提交成功，申请号 " + appId);
                main.status("已提交申请 " + appId);
                refresh();
            } catch (BusinessException ex) {
                Ui.error(main.window(), ex.getMessage());
            }
        });
    }

    @FXML
    private void onApplications() {
        main.showLandlordApplicationsFor(property.getUnitNo());
    }

    @FXML
    private void onEdit() {
        main.closeTab(tab);
        main.openPropertyEditor(property.getUnitNo());
    }

    @FXML
    private void onDelete() {
        if (!Ui.confirm(main.window(), "确认删除房源 " + property.getUnitNo() + "？")) {
            return;
        }
        try {
            AppContext.store().deleteProperty(property.getUnitNo());
            Ui.info(main.window(), "房源已删除");
            main.closeTab(tab);
            main.showPage("房源管理");
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    @FXML
    private void onBack() {
        main.closeTab(tab);
    }
}