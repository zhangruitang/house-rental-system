package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.PropertyKind;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.util.Ui;
import org.example.houserentalsystem.util.Validators;

import java.math.BigDecimal;

/** 房源录入/编辑。中介自动取本人；管理员可选择受托中介。 */
public class PropertyEditorController implements PageController, Refreshable {

    @FXML
    private Label titleLabel;
    @FXML
    private TextField unitNoField;
    @FXML
    private ComboBox<PropertyKind> kindBox;
    @FXML
    private TextField layoutField;
    @FXML
    private TextField areaField;
    @FXML
    private TextField rentField;
    @FXML
    private TextField locationField;
    @FXML
    private TextField ownerIdNoField;
    @FXML
    private Label ownerValue;
    @FXML
    private ComboBox<Account> agentBox;
    @FXML
    private Label agentValue;
    @FXML
    private Button saveButton;

    private MainController main;
    private Tab tab;
    private Property editing;
    private Account selectedOwner;

    @FXML
    public void initialize() {
        kindBox.getItems().setAll(PropertyKind.values());
        kindBox.getSelectionModel().selectFirst();
        agentBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Account account) {
                return account == null ? "" : account.displayName() + "（" + account.getStaffNo() + "）";
            }

            @Override
            public Account fromString(String string) {
                return null;
            }
        });
    }

    @Override
    public void init(MainController main) {
        this.main = main;
        this.tab = null;
        this.editing = null;
        resetForNew();
    }

    public void init(MainController main, String unitNo, Tab tab) {
        this.main = main;
        this.tab = tab;
        this.editing = unitNo == null ? null : AppContext.store().property(unitNo);
        if (unitNo != null && editing == null) {
            Ui.warn(main.window(), "房源不存在");
            main.closeTab(tab);
            return;
        }
        if (editing != null && AppContext.user().getRole() == Role.AGENT
                && editing.getAgentId() != AppContext.user().getAccountId()) {
            Ui.warn(main.window(), "只能编辑本人受托房产");
            main.closeTab(tab);
            return;
        }
        if (editing == null) {
            resetForNew();
        } else {
            fill();
        }
    }

    @Override
    public void refresh() {
        if (tab == null) {
            resetForNew();
        }
    }

    private void resetForNew() {
        editing = null;
        selectedOwner = null;
        titleLabel.setText("录入房源");
        unitNoField.clear();
        unitNoField.setEditable(true);
        unitNoField.setDisable(false);
        kindBox.getSelectionModel().selectFirst();
        layoutField.clear();
        areaField.clear();
        rentField.clear();
        locationField.clear();
        ownerIdNoField.clear();
        ownerValue.setText("未关联");
        setupAgents(null);
    }

    private void fill() {
        titleLabel.setText("编辑房源 · " + editing.getUnitNo());
        unitNoField.setText(editing.getUnitNo());
        unitNoField.setEditable(false);
        unitNoField.setDisable(true);
        kindBox.getSelectionModel().select(editing.getKind());
        layoutField.setText(editing.getLayoutName());
        areaField.setText(editing.getAreaM2().toPlainString());
        rentField.setText(editing.getAskRent().toPlainString());
        locationField.setText(editing.getLocation());
        Account owner = AppContext.store().accountById(editing.getOwnerId());
        selectedOwner = owner;
        ownerIdNoField.setText(owner == null ? "" : owner.getIdNo());
        ownerValue.setText(owner == null ? "未关联" : owner.displayName() + "（" + owner.getIdNo() + "）");
        setupAgents(editing.getAgentId());
    }

    private void setupAgents(Integer agentId) {
        Role role = AppContext.user().getRole();
        if (role == Role.AGENT) {
            agentBox.setVisible(false);
            agentBox.setManaged(false);
            Account self = AppContext.user();
            agentValue.setText(describeAgent(self));
            return;
        }
        agentBox.setVisible(true);
        agentBox.setManaged(true);
        agentBox.getItems().setAll(AppContext.store().accounts(Role.AGENT));
        if (agentId != null) {
            agentBox.getItems().stream().filter(a -> a.getAccountId() == agentId).findFirst()
                    .ifPresent(a -> agentBox.getSelectionModel().select(a));
        }
        if (agentBox.getSelectionModel().isEmpty() && !agentBox.getItems().isEmpty()) {
            agentBox.getSelectionModel().selectFirst();
        }
        agentBox.valueProperty().addListener((observable, old, selected) ->
                agentValue.setText(describeAgent(selected)));
        agentValue.setText(describeAgent(agentBox.getValue()));
    }

    private String describeAgent(Account agent) {
        if (agent == null) {
            return "未选择";
        }
        Company company = AppContext.store().company(agent.getCompanyNo());
        return agent.displayName() + "（人员编号 " + agent.getStaffNo() + "）"
                + (company == null ? "" : "\n" + company.getCompanyName() + " / " + company.getPhone());
    }

    @FXML
    private void onFindOwner() {
        String error = Validators.identity(ownerIdNoField.getText());
        if (error != null) {
            Ui.warn(main.window(), error);
            return;
        }
        Account owner = AppContext.store().accountByIdNo(ownerIdNoField.getText().trim());
        if (owner == null || owner.getRole() != Role.LANDLORD) {
            selectedOwner = null;
            ownerValue.setText("未找到房东");
            Ui.info(main.window(), "未找到该身份证号对应的房东账户");
            return;
        }
        selectedOwner = owner;
        ownerValue.setText(owner.displayName() + "（" + owner.getIdNo() + "）");
    }

    @FXML
    private void onSave() {
        String error = Validators.firstError(
                Validators.unitNo(unitNoField.getText()),
                layoutField.getText() == null || layoutField.getText().isBlank() ? "户型不能为空" : null,
                Validators.text(locationField.getText(), "完整位置", 240));
        if (error != null) {
            Ui.warn(main.window(), error);
            return;
        }
        BigDecimal area;
        BigDecimal rent;
        try {
            area = new BigDecimal(areaField.getText().trim());
            rent = new BigDecimal(rentField.getText().trim());
        } catch (RuntimeException ex) {
            Ui.warn(main.window(), "面积和月租必须是有效数字");
            return;
        }
        error = Validators.firstError(Validators.positive(area, "面积"), Validators.positive(rent, "挂牌月租"));
        if (error != null) {
            Ui.warn(main.window(), error);
            return;
        }
        if (selectedOwner == null || !selectedOwner.getIdNo().equals(ownerIdNoField.getText().trim())) {
            Ui.warn(main.window(), "请先按身份证号查询并关联房东");
            return;
        }
        Account agent;
        if (AppContext.user().getRole() == Role.AGENT) {
            agent = AppContext.user();
        } else {
            agent = agentBox.getSelectionModel().getSelectedItem();
            if (agent == null) {
                Ui.warn(main.window(), "请选择受托中介");
                return;
            }
        }
        Property property = new Property();
        property.setUnitNo(unitNoField.getText().trim());
        property.setOwnerId(selectedOwner.getAccountId());
        property.setAgentId(agent.getAccountId());
        property.setLayoutName(layoutField.getText().trim());
        property.setAreaM2(area);
        property.setKind(kindBox.getSelectionModel().getSelectedItem());
        property.setAskRent(rent);
        property.setLocation(locationField.getText().trim());
        try {
            AppContext.store().saveProperty(property, editing == null);
            Ui.info(main.window(), editing == null ? "房源录入成功" : "房源修改成功");
            if (tab != null) {
                main.closeTab(tab);
                main.openPropertyDetail(property.getUnitNo());
            } else {
                main.status("房源 " + property.getUnitNo() + " 已保存");
                resetForNew();
            }
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        if (tab != null) {
            main.closeTab(tab);
        } else {
            resetForNew();
        }
    }
}