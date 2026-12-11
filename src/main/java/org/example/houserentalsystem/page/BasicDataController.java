package org.example.houserentalsystem.page;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.CachedPage;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.TableExporter;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.DetailGrid;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.Option;
import org.example.houserentalsystem.ui.PictureView;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
public final class BasicDataController implements PageLoader.SessionAware {
    private static final int PAGE_SIZE = 6;
    private static final List<String> ACCOUNT_TITLES =
            List.of("账户编号", "登录名", "姓名", "性别", "联系电话", "身份证号", "中介编号");
    private record MasterFilter(String keyword, String identity, String phone, Company company,
                               int page, Object selected, String pageNumber) {
    }
    private record Row(Object object, List<String> values) {
    }
    private AppSession session;
    private int page = 1;
    private Object selected;
    private double[] masterWidths;
    private final Map<Integer, MasterFilter> masterFilters = new HashMap<>();
    @FXML
    private GridPane pageRoot;
    @FXML
    private TabPane categoryTabs;
    @FXML
    private TextField keywordField;
    @FXML
    private TextField identityFilter;
    @FXML
    private TextField phoneFilter;
    @FXML
    private HBox companyFilter;
    @FXML
    private ComboBox<Option<Company>> companyFilterCombo;
    @FXML
    private TableView<Row> accountTable;
    @FXML
    private TableColumn<Row, String> accountColumn0;
    @FXML
    private TableColumn<Row, String> accountColumn1;
    @FXML
    private TableColumn<Row, String> accountColumn2;
    @FXML
    private TableColumn<Row, String> accountColumn3;
    @FXML
    private TableColumn<Row, String> accountColumn4;
    @FXML
    private TableColumn<Row, String> accountColumn5;
    @FXML
    private TableColumn<Row, String> accountColumn6;
    @FXML
    private TableView<Row> companyTable;
    @FXML
    private TableColumn<Row, String> companyColumn0;
    @FXML
    private TableColumn<Row, String> companyColumn1;
    @FXML
    private TableColumn<Row, String> companyColumn2;
    @FXML
    private TableColumn<Row, String> companyColumn3;
    @FXML
    private TableColumn<Row, String> companyColumn4;
    @FXML
    private GridPane selectionInfoGrid;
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
    private Button addButton;
    @FXML
    private Button openButton;
    @FXML
    private Button editButton;
    @FXML
    private Button deleteButton;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session) {
        session.navigator().openRoot("基础资料维护", () -> CachedPage.show(session, "基础资料维护", () -> {
            PageLoader.Loaded<BasicDataController> loaded =
                    PageLoader.load("admin-basic-data-management.fxml", session);
            BasicDataController page = loaded.controller();
            return new CachedPage.LoadedPage(loaded.root(), page::refresh);
        }));
    }
    @FXML
    private void initialize() {
        Option.fill(companyFilterCombo, companies());
        bindColumn(accountColumn0, 0);
        bindColumn(accountColumn1, 1);
        bindColumn(accountColumn2, 2);
        bindColumn(accountColumn3, 3);
        bindColumn(accountColumn4, 4);
        bindColumn(accountColumn5, 5);
        bindColumn(accountColumn6, 6);
        bindColumn(companyColumn0, 0);
        bindColumn(companyColumn1, 1);
        bindColumn(companyColumn2, 2);
        bindColumn(companyColumn3, 3);
        bindColumn(companyColumn4, 4);
        accountTable.getSelectionModel().selectedItemProperty().addListener((observable, old, current) -> {
            selected = current == null ? null : current.object();
            fillSelection();
        });
        companyTable.getSelectionModel().selectedItemProperty().addListener((observable, old, current) -> {
            selected = current == null ? null : current.object();
            fillSelection();
        });
        categoryTabs.getSelectionModel().selectedIndexProperty().addListener((observable, old, current) ->
                switchCategory(old.intValue(), current.intValue()));
        keywordField.setOnAction(event -> handleSearch());
        pageNumberField.setOnAction(event -> handleJump());
        new WorkspaceShell(session, pageRoot, "基础资料维护", this::handleExport).install();
        refresh();
    }
    private void switchCategory(int previous, int current) {
        masterFilters.put(previous, new MasterFilter(
                keywordField.getText().trim(),
                identityFilter.getText().trim(),
                phoneFilter.getText().trim(),
                Option.value(companyFilterCombo),
                page,
                selected,
                pageNumberField.getText().trim()));
        MasterFilter saved = masterFilters.getOrDefault(current, new MasterFilter("", "", "", null, 1, null, ""));
        keywordField.setText(saved.keyword());
        identityFilter.setText(saved.identity());
        phoneFilter.setText(saved.phone());
        Option.select(companyFilterCombo, saved.company());
        pageNumberField.setText(saved.pageNumber());
        page = saved.page();
        selected = saved.selected();
        refresh();
    }
    @FXML
    private void handleSearch() {
        page = 1;
        selected = null;
        refresh();
    }
    @FXML
    private void handleReset() {
        keywordField.clear();
        identityFilter.clear();
        phoneFilter.clear();
        Option.select(companyFilterCombo, null);
        page = 1;
        selected = null;
        refresh();
    }
    @FXML
    private void handlePreviousPage() {
        page--;
        refresh();
    }
    @FXML
    private void handleNextPage() {
        page++;
        refresh();
    }
    @FXML
    private void handleJump() {
        try {
            int number = Integer.parseInt(pageNumberField.getText().trim());
            if (number < 1) {
                throw new NumberFormatException();
            }
            page = number;
            refresh();
        } catch (NumberFormatException failure) {
            notice("页码须为正整数");
        }
    }
    @FXML
    private void handleAdd() {
        if (category() == 3) {
            CompanyEditController.open(session, null, () -> session.navigator().back());
        } else {
            PersonEditController.open(session, null, category() == 1 ? Role.LANDLORD : Role.AGENT,
                    () -> session.navigator().back());
        }
    }
    @FXML
    private void handleOpen() {
        if (selected != null) {
            EntryDetailController.open(session, selected, () -> session.navigator().back());
        }
    }
    @FXML
    private void handleEdit() {
        if (selected instanceof Property property) {
            PropertyEditController.open(session, property, () -> session.navigator().back());
        } else if (selected instanceof Company company) {
            CompanyEditController.open(session, company, () -> session.navigator().back());
        } else if (selected instanceof Account account) {
            PersonEditController.open(session, account, account.getRole(), () -> session.navigator().back());
        }
    }
    @FXML
    private void handleDelete() {
        try {
            if (selected == null || !Dialogs.confirm(session.stage(), "确认删除选中的资料？")) {
                return;
            }
            if (selected instanceof Property property) {
                deleteProperty(property.getUnitNo());
            } else if (selected instanceof Company company) {
                deleteCompany(company.getCompanyNo());
            } else if (selected instanceof Account account) {
                deleteAccount(account.getAccountId());
            }
            selected = null;
            refresh();
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handleExport() {
        TableExporter.export(session, "基础资料维护", category() == 3 ? companyTable : accountTable);
    }
    private void refresh() {
        try {
            boolean companyTab = category() == 3;
            List<?> all = entries();
            int max = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
            page = Math.clamp(page, 1, max);
            List<?> rows = all.subList((page - 1) * PAGE_SIZE, Math.min(page * PAGE_SIZE, all.size()));
            masterColumns();
            String previous = selected == null ? null : key(selected);
            List<Row> tableRows = rows.stream().map(this::toRow).toList();
            TableView<Row> table = companyTab ? companyTable : accountTable;
            table.getItems().setAll(tableRows);
            if (!tableRows.isEmpty()) {
                table.getSelectionModel().selectFirst();
            }
            if (previous != null) {
                for (Row row : tableRows) {
                    if (key(row.object()).equals(previous)) {
                        table.getSelectionModel().select(row);
                    }
                }
            }
            Row current = table.getSelectionModel().getSelectedItem();
            selected = current == null ? null : current.object();
            fillSelection();
            pageInfoLabel.setText("共 " + all.size() + " 条 · " + page + " / " + max + " 页");
            previousPageButton.setDisable(page <= 1);
            nextPageButton.setDisable(page >= max);
            notice("");
            PictureView.visible(addButton, session.isAdmin() && category() != 0);
            PictureView.visible(editButton, session.isAdmin());
            PictureView.visible(deleteButton, session.isAdmin());
        } catch (Exception failure) {
            notice(failure.getMessage());
        }
    }
    private int category() {
        return categoryTabs.getSelectionModel().getSelectedIndex();
    }
    private void masterColumns() {
        boolean company = category() == 3;
        PictureView.visible(accountTable, !company);
        PictureView.visible(companyTable, company);
        for (int i = 0; i < accountTable.getColumns().size(); i++) {
            accountTable.getColumns().get(i).setText(ACCOUNT_TITLES.get(i));
            accountTable.getColumns().get(i).setVisible(i != 6 || category() == 2);
        }
        if (!company) {
            if (masterWidths == null) {
                masterWidths = new double[accountTable.getColumns().size()];
                for (int i = 0; i < masterWidths.length; i++) {
                    masterWidths[i] = accountTable.getColumns().get(i).getPrefWidth();
                }
            }
            boolean agent = category() == 2;
            double[] extra = agent ? null : new double[]{0, 10, 20, 10, 25, 15};
            for (int i = 0; i < masterWidths.length; i++) {
                accountTable.getColumns().get(i).setPrefWidth(
                        masterWidths[i] + (extra == null || i >= extra.length ? 0 : extra[i]));
            }
        }
        PictureView.visible(companyFilter, category() == 2);
    }
    private List<?> entries() {
        String keyword = keywordField.getText().trim();
        String identity = identityFilter.getText().trim();
        String phone = phoneFilter.getText().trim();
        int category = category();
        Company company = Option.value(companyFilterCombo);
        if (category == 3) {
            return companies().stream()
                    .filter(item -> (item.getCompanyName() + item.getLegalName()).contains(keyword))
                    .filter(item -> item.getCompanyNo().contains(identity))
                    .filter(item -> item.getPhone().contains(phone))
                    .toList();
        }
        Role role = category == 0 ? Role.TENANT : category == 1 ? Role.LANDLORD : Role.AGENT;
        return accounts(role).stream()
                .filter(item -> (item.getFullName() + item.getLoginName()).contains(keyword))
                .filter(item -> (item.getAccountId() + " " + item.getIdNo() + " " + item.getStaffNo()).contains(identity))
                .filter(item -> item.getPhone().contains(phone))
                .filter(item -> role != Role.AGENT || company == null
                        || Objects.equals(item.getCompanyNo(), company.getCompanyNo()))
                .toList();
    }
    private static void bindColumn(TableColumn<Row, String> column, int index) {
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                index < cell.getValue().values().size() ? cell.getValue().values().get(index) : ""));
    }
    private Row toRow(Object item) {
        if (item instanceof Account account) {
            return new Row(account, List.of(
                    "" + account.getAccountId(),
                    Objects.toString(account.getLoginName(), ""),
                    Objects.toString(account.displayName(), ""),
                    Objects.toString(account.getSex(), ""),
                    Objects.toString(account.getPhone(), ""),
                    Objects.toString(account.getIdNo(), ""),
                    Objects.toString(account.getStaffNo(), "")));
        }
        Company company = (Company) item;
        return new Row(company, List.of(
                Objects.toString(company.getCompanyNo(), ""),
                Objects.toString(company.getCompanyName(), ""),
                Objects.toString(company.getLegalName(), ""),
                Objects.toString(company.getPhone(), ""),
                Objects.toString(company.getIntro(), "")));
    }
    private static String key(Object item) {
        return switch (item) {
            case Account account -> "" + account.getAccountId();
            case Company company -> company.getCompanyNo();
            case Property property -> property.getUnitNo();
            default -> Objects.toString(item, "");
        };
    }
    private void fillSelection() {
        if (selected instanceof Account account) {
            DetailGrid.fill(selectionInfoGrid,
                    "账户编号：" + account.getAccountId()
                            + "\n登录名：" + account.getLoginName()
                            + "\n角色：" + account.getRole()
                            + "\n姓名：" + account.displayName()
                            + "\n性别：" + account.getSex()
                            + "\n身份证号：" + account.getIdNo()
                            + "\n联系电话：" + account.getPhone()
                            + (account.getRole() == Role.AGENT
                            ? "\n中介编号：" + account.getStaffNo() + "\n所属公司：" + companyName(account.getAccountId())
                            : ""));
        } else if (selected instanceof Company company) {
            String intro = Objects.toString(company.getIntro(), "");
            DetailGrid.fill(selectionInfoGrid,
                    "公司编号：" + company.getCompanyNo()
                            + "\n公司名称：" + company.getCompanyName()
                            + "\n法人姓名：" + company.getLegalName()
                            + "\n联系电话：" + company.getPhone()
                            + "\n说明：" + (intro.length() > 120 ? "历史长说明，可在详情中完整查看" : intro));
        } else {
            DetailGrid.fill(selectionInfoGrid, "暂无符合条件的记录");
        }
        openButton.setDisable(selected == null);
        editButton.setDisable(selected == null);
        deleteButton.setDisable(selected == null);
    }
    private void notice(String message) {
        messageLabel.setText(message == null ? "" : message);
        PictureView.visible(messageLabel, message != null && !message.isBlank());
    }
    private String companyName(int accountId) {
        Account account = account(accountId);
        Company company = account == null ? null : company(account.getCompanyNo());
        return company == null ? "未记录" : company.getCompanyName();
    }
    private List<Account> accounts(Role role) {
        List<Account> accounts = new ArrayList<>();
        String sql = "select * from v_account_role where role_name = ? order by account_id";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, role.getLabel());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    accounts.add(RowMappers.account(rs));
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return accounts;
    }
    private Account account(int accountId) {
        String sql = "select * from v_account_role where account_id = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? RowMappers.account(rs) : null;
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
    private List<Company> companies() {
        List<Company> companies = new ArrayList<>();
        String sql = "select * from company order by company_no";
        try (Statement statement = session.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                companies.add(RowMappers.company(rs));
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return companies;
    }
    private Company company(String companyNo) {
        if (companyNo == null) {
            return null;
        }
        String sql = "select * from company where company_no = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, companyNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? RowMappers.company(rs) : null;
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
    private void deleteAccount(int accountId) {
        if (!session.isAdmin()) {
            throw new BusinessException("当前角色无权执行此操作");
        }
        Tx.run(session.connection(), () -> {
            for (String sql : List.of("delete from tenant where account_id = ?",
                    "delete from landlord where account_id = ?",
                    "delete from agent where account_id = ?",
                    "delete from admin_user where account_id = ?",
                    "delete from person where account_id = ?",
                    "delete from account where account_id = ?")) {
                try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
                    ps.setInt(1, accountId);
                    ps.executeUpdate();
                }
            }
            return null;
        });
    }
    private void deleteCompany(String companyNo) {
        if (!session.isAdmin()) {
            throw new BusinessException("当前角色无权执行此操作");
        }
        Tx.run(session.connection(), () -> {
            try (PreparedStatement ps = session.connection()
                    .prepareStatement("delete from company where company_no = ?")) {
                ps.setString(1, companyNo);
                ps.executeUpdate();
            }
            return null;
        });
    }
    private void deleteProperty(String unitNo) {
        if (!session.isAdmin()) {
            throw new BusinessException("当前角色无权执行此操作");
        }
        Tx.run(session.connection(), () -> {
            for (String sql : List.of("delete from property_photo where unit_no = ?",
                    "delete from property_facility where unit_no = ?",
                    "delete from property_tag where unit_no = ?",
                    "delete from property where unit_no = ?")) {
                try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
                    ps.setString(1, unitNo);
                    ps.executeUpdate();
                }
            }
            return null;
        });
    }
}
