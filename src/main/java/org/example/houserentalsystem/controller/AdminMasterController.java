package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.controller.Dialogs.PersonForm;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.util.Ui;

import java.util.List;

/** 管理员基础资料管理：租客、房东、中介、租赁公司四类。 */
public class AdminMasterController implements PageController, Refreshable {

    @FXML
    private TextField tenantKeywordField;
    @FXML
    private TextField tenantIdField;
    @FXML
    private TextField tenantIdNoField;
    @FXML
    private TextField tenantPhoneField;
    @FXML
    private TableView<Account> tenantTable;
    @FXML
    private TableColumn<Account, ?> tenantAccCol;
    @FXML
    private TableColumn<Account, ?> tenantLoginCol;
    @FXML
    private TableColumn<Account, ?> tenantNameCol;
    @FXML
    private TableColumn<Account, ?> tenantSexCol;
    @FXML
    private TableColumn<Account, ?> tenantPhoneCol;
    @FXML
    private TableColumn<Account, ?> tenantIdNoCol;
    @FXML
    private Button editTenantButton;
    @FXML
    private Button deleteTenantButton;

    @FXML
    private TextField landlordKeywordField;
    @FXML
    private TextField landlordIdField;
    @FXML
    private TextField landlordIdNoField;
    @FXML
    private TextField landlordPhoneField;
    @FXML
    private TableView<Account> landlordTable;
    @FXML
    private TableColumn<Account, ?> landlordAccCol;
    @FXML
    private TableColumn<Account, ?> landlordLoginCol;
    @FXML
    private TableColumn<Account, ?> landlordNameCol;
    @FXML
    private TableColumn<Account, ?> landlordSexCol;
    @FXML
    private TableColumn<Account, ?> landlordPhoneCol;
    @FXML
    private TableColumn<Account, ?> landlordIdNoCol;
    @FXML
    private Button editLandlordButton;
    @FXML
    private Button deleteLandlordButton;

    @FXML
    private TextField agentKeywordField;
    @FXML
    private TextField agentStaffField;
    @FXML
    private TextField agentPhoneField;
    @FXML
    private ComboBox<Company> agentCompanyFilterBox;
    @FXML
    private TableView<Account> agentTable;
    @FXML
    private TableColumn<Account, ?> agentAccCol;
    @FXML
    private TableColumn<Account, ?> agentStaffCol;
    @FXML
    private TableColumn<Account, ?> agentLoginCol;
    @FXML
    private TableColumn<Account, ?> agentNameCol;
    @FXML
    private TableColumn<Account, ?> agentSexCol;
    @FXML
    private TableColumn<Account, ?> agentPhoneCol;
    @FXML
    private TableColumn<Account, ?> agentCompanyCol;
    @FXML
    private Button editAgentButton;
    @FXML
    private Button deleteAgentButton;

    @FXML
    private TextField companyKeywordField;
    @FXML
    private TextField companyNoField;
    @FXML
    private TextField companyLegalField;
    @FXML
    private TextField companyPhoneField;
    @FXML
    private TableView<Company> companyTable;
    @FXML
    private TableColumn<Company, ?> companyNoCol;
    @FXML
    private TableColumn<Company, ?> companyNameCol;
    @FXML
    private TableColumn<Company, ?> companyLegalCol;
    @FXML
    private TableColumn<Company, ?> companyPhoneCol;
    @FXML
    private TableColumn<Company, ?> companyIntroCol;
    @FXML
    private Button editCompanyButton;
    @FXML
    private Button deleteCompanyButton;

    private MainController main;

    @FXML
    public void initialize() {
        Ui.text(tenantAccCol, a -> String.valueOf(a.getAccountId()));
        Ui.text(tenantLoginCol, Account::getLoginName);
        Ui.text(tenantNameCol, Account::getFullName);
        Ui.text(tenantSexCol, Account::getSex);
        Ui.text(tenantPhoneCol, Account::getPhone);
        Ui.text(tenantIdNoCol, Account::getIdNo);

        Ui.text(landlordAccCol, a -> String.valueOf(a.getAccountId()));
        Ui.text(landlordLoginCol, Account::getLoginName);
        Ui.text(landlordNameCol, Account::getFullName);
        Ui.text(landlordSexCol, Account::getSex);
        Ui.text(landlordPhoneCol, Account::getPhone);
        Ui.text(landlordIdNoCol, Account::getIdNo);

        Ui.text(agentAccCol, a -> String.valueOf(a.getAccountId()));
        Ui.text(agentStaffCol, Account::getStaffNo);
        Ui.text(agentLoginCol, Account::getLoginName);
        Ui.text(agentNameCol, Account::getFullName);
        Ui.text(agentSexCol, Account::getSex);
        Ui.text(agentPhoneCol, Account::getPhone);
        Ui.text(agentCompanyCol, a -> {
            Company company = AppContext.store().company(a.getCompanyNo());
            return company == null ? "—" : company.getCompanyName();
        });

        Ui.text(companyNoCol, Company::getCompanyNo);
        Ui.text(companyNameCol, Company::getCompanyName);
        Ui.text(companyLegalCol, Company::getLegalName);
        Ui.text(companyPhoneCol, Company::getPhone);
        Ui.text(companyIntroCol, Company::getIntro);

        agentCompanyFilterBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Company company) {
                return company == null ? "全部公司" : company.getCompanyName();
            }

            @Override
            public Company fromString(String string) {
                return null;
            }
        });

        bindEditDelete(tenantTable, editTenantButton, deleteTenantButton);
        bindEditDelete(landlordTable, editLandlordButton, deleteLandlordButton);
        bindEditDelete(agentTable, editAgentButton, deleteAgentButton);
        bindEditDelete(companyTable, editCompanyButton, deleteCompanyButton);

        tenantTable.setRowFactory(view -> rowDoubleClick(this::onEditTenant));
        landlordTable.setRowFactory(view -> rowDoubleClick(this::onEditLandlord));
        agentTable.setRowFactory(view -> rowDoubleClick(this::onEditAgent));
        companyTable.setRowFactory(view -> rowDoubleClick(() -> editCompany()));
    }

    private <T> void bindEditDelete(TableView<T> table, Button edit, Button delete) {
        edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        delete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
    }

    private <T> javafx.scene.control.TableRow<T> rowDoubleClick(Runnable action) {
        javafx.scene.control.TableRow<T> row = new javafx.scene.control.TableRow<>();
        row.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && !row.isEmpty()) {
                action.run();
            }
        });
        return row;
    }

    @Override
    public void init(MainController main) {
        this.main = main;
        refresh();
    }

    @Override
    public void refresh() {
        loadCompanyFilter();
        reloadTenants();
        reloadLandlords();
        reloadAgents();
        reloadCompanies();
    }

    private void loadCompanyFilter() {
        String selectedNo = agentCompanyFilterBox.getSelectionModel().getSelectedItem() == null ? null
                : agentCompanyFilterBox.getSelectionModel().getSelectedItem().getCompanyNo();
        agentCompanyFilterBox.getItems().setAll(AppContext.store().companies());
        if (selectedNo != null) {
            agentCompanyFilterBox.getItems().stream()
                    .filter(c -> c.getCompanyNo().equals(selectedNo)).findFirst()
                    .ifPresent(c -> agentCompanyFilterBox.getSelectionModel().select(c));
        }
    }

    // ==================== 租客 ====================

    private void reloadTenants() {
        List<Account> accounts = AppContext.store().accounts(Role.TENANT).stream()
                .filter(this::matchTenantFilters)
                .toList();
        tenantTable.getItems().setAll(accounts);
    }

    private boolean matchTenantFilters(Account account) {
        String keyword = value(tenantKeywordField.getText());
        return (account.getLoginName() + account.getFullName()).contains(keyword)
                && String.valueOf(account.getAccountId()).contains(value(tenantIdField.getText()))
                && value(account.getIdNo()).contains(value(tenantIdNoField.getText()))
                && value(account.getPhone()).contains(value(tenantPhoneField.getText()));
    }

    @FXML
    private void onSearchTenant() {
        reloadTenants();
    }

    @FXML
    private void onResetTenant() {
        tenantKeywordField.clear();
        tenantIdField.clear();
        tenantIdNoField.clear();
        tenantPhoneField.clear();
        reloadTenants();
    }

    @FXML
    private void onAddTenant() {
        addPerson(Role.TENANT);
    }

    @FXML
    private void onEditTenant() {
        editPerson(tenantTable.getSelectionModel().getSelectedItem());
    }

    @FXML
    private void onDeleteTenant() {
        deleteAccount(tenantTable.getSelectionModel().getSelectedItem());
    }

    // ==================== 房东 ====================

    private void reloadLandlords() {
        List<Account> accounts = AppContext.store().accounts(Role.LANDLORD).stream()
                .filter(account -> {
                    String keyword = value(landlordKeywordField.getText());
                    return (account.getLoginName() + account.getFullName()).contains(keyword)
                            && String.valueOf(account.getAccountId()).contains(value(landlordIdField.getText()))
                            && value(account.getIdNo()).contains(value(landlordIdNoField.getText()))
                            && value(account.getPhone()).contains(value(landlordPhoneField.getText()));
                })
                .toList();
        landlordTable.getItems().setAll(accounts);
    }

    @FXML
    private void onSearchLandlord() {
        reloadLandlords();
    }

    @FXML
    private void onResetLandlord() {
        landlordKeywordField.clear();
        landlordIdField.clear();
        landlordIdNoField.clear();
        landlordPhoneField.clear();
        reloadLandlords();
    }

    @FXML
    private void onAddLandlord() {
        addPerson(Role.LANDLORD);
    }

    @FXML
    private void onEditLandlord() {
        editPerson(landlordTable.getSelectionModel().getSelectedItem());
    }

    @FXML
    private void onDeleteLandlord() {
        deleteAccount(landlordTable.getSelectionModel().getSelectedItem());
    }

    // ==================== 中介 ====================

    private void reloadAgents() {
        Company company = agentCompanyFilterBox.getSelectionModel().getSelectedItem();
        List<Account> accounts = AppContext.store().accounts(Role.AGENT).stream()
                .filter(account -> {
                    String keyword = value(agentKeywordField.getText());
                    return (account.getLoginName() + account.getFullName()).contains(keyword)
                            && value(account.getStaffNo()).contains(value(agentStaffField.getText()))
                            && value(account.getPhone()).contains(value(agentPhoneField.getText()))
                            && (company == null || company.getCompanyNo().equals(account.getCompanyNo()));
                })
                .toList();
        agentTable.getItems().setAll(accounts);
    }

    @FXML
    private void onSearchAgent() {
        reloadAgents();
    }

    @FXML
    private void onResetAgent() {
        agentKeywordField.clear();
        agentStaffField.clear();
        agentPhoneField.clear();
        agentCompanyFilterBox.getSelectionModel().clearSelection();
        reloadAgents();
    }

    @FXML
    private void onAddAgent() {
        addPerson(Role.AGENT);
    }

    @FXML
    private void onEditAgent() {
        editPerson(agentTable.getSelectionModel().getSelectedItem());
    }

    @FXML
    private void onDeleteAgent() {
        deleteAccount(agentTable.getSelectionModel().getSelectedItem());
    }

    // ==================== 公司 ====================

    private void reloadCompanies() {
        List<Company> companies = AppContext.store().companies().stream()
                .filter(company -> {
                    String keyword = value(companyKeywordField.getText());
                    return company.getCompanyName().contains(keyword)
                            && value(company.getCompanyNo()).contains(value(companyNoField.getText()))
                            && value(company.getLegalName()).contains(value(companyLegalField.getText()))
                            && value(company.getPhone()).contains(value(companyPhoneField.getText()));
                })
                .toList();
        companyTable.getItems().setAll(companies);
    }

    @FXML
    private void onSearchCompany() {
        reloadCompanies();
    }

    @FXML
    private void onResetCompany() {
        companyKeywordField.clear();
        companyNoField.clear();
        companyLegalField.clear();
        companyPhoneField.clear();
        reloadCompanies();
    }

    @FXML
    private void onAddCompany() {
        Company company = Dialogs.company(main.window(), null);
        if (company == null) {
            return;
        }
        try {
            AppContext.store().saveCompany(company, true);
            refresh();
            main.status("租赁公司 " + company.getCompanyName() + " 已创建");
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    @FXML
    private void onEditCompany() {
        editCompany();
    }

    @FXML
    private void onDeleteCompany() {
        Company selected = companyTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        if (!Ui.confirm(main.window(), "确认删除公司 " + selected.getCompanyName() + "？")) {
            return;
        }
        try {
            AppContext.store().deleteCompany(selected.getCompanyNo());
            refresh();
            main.status("租赁公司已删除");
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    // ==================== 公共操作 ====================

    private void addPerson(Role role) {
        List<Company> companies = AppContext.store().companies();
        if (role == Role.AGENT && companies.isEmpty()) {
            Ui.warn(main.window(), "请先创建至少一家租赁公司，再新增中介");
            return;
        }
        PersonForm form = Dialogs.person(main.window(), role, null, companies);
        if (form == null) {
            return;
        }
        try {
            AppContext.store().saveAccount(form.account(), form.password(), true);
            refresh();
            main.status("已新增" + role.getLabel() + "：" + form.account().displayName());
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    private void editPerson(Account account) {
        if (account == null) {
            return;
        }
        PersonForm form = Dialogs.person(main.window(), account.getRole(), account,
                AppContext.store().companies());
        if (form == null) {
            return;
        }
        try {
            AppContext.store().saveAccount(form.account(), form.password(), false);
            refresh();
            main.status("已更新" + account.getRole().getLabel() + "：" + form.account().displayName());
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    private void deleteAccount(Account account) {
        if (account == null) {
            return;
        }
        if (!Ui.confirm(main.window(), "确认删除" + account.getRole().getLabel()
                + " " + account.displayName() + "？")) {
            return;
        }
        try {
            AppContext.store().deleteAccount(account.getAccountId());
            refresh();
            main.status("已删除" + account.getRole().getLabel());
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    private void editCompany() {
        Company selected = companyTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        Company edited = Dialogs.company(main.window(), selected);
        if (edited == null) {
            return;
        }
        try {
            AppContext.store().saveCompany(edited, false);
            refresh();
            main.status("租赁公司已更新");
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    private String value(String text) {
        return text == null ? "" : text.trim();
    }
}