package org.example.houserentalsystem.page;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.CachedPage;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.TableExporter;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.PropertyKind;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.DetailGrid;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.Option;
import org.example.houserentalsystem.ui.PictureView;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
public final class AdminPropertiesController implements PageLoader.SessionAware {
    private static final int PAGE_SIZE = 8;
    private record Row(Property property, List<String> values) {
    }
    private AppSession session;
    private int page = 1;
    private Property selected;
    @FXML
    private GridPane pageRoot;
    @FXML
    private TextField keywordField;
    @FXML
    private ComboBox<Option<PropertyKind>> kindFilter;
    @FXML
    private ComboBox<Option<String>> layoutFilter;
    @FXML
    private TextField areaMinField;
    @FXML
    private TextField areaMaxField;
    @FXML
    private TextField rentMinField;
    @FXML
    private TextField rentMaxField;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private ComboBox<Option<Account>> ownerFilter;
    @FXML
    private ComboBox<Option<Account>> agentFilter;
    @FXML
    private ComboBox<Option<Company>> companyFilterCombo;
    @FXML
    private ComboBox<Option<String>> occupiedFilter;
    @FXML
    private TableView<Row> propertyTable;
    @FXML
    private TableColumn<Row, String> propertyColumn0;
    @FXML
    private TableColumn<Row, String> propertyColumn1;
    @FXML
    private TableColumn<Row, String> propertyColumn2;
    @FXML
    private TableColumn<Row, String> propertyColumn3;
    @FXML
    private TableColumn<Row, String> propertyColumn4;
    @FXML
    private TableColumn<Row, String> propertyColumn5;
    @FXML
    private TableColumn<Row, String> propertyColumn6;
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
        session.navigator().openRoot("房源管理", () -> CachedPage.show(session, "房源管理", () -> {
            PageLoader.Loaded<AdminPropertiesController> loaded =
                    PageLoader.load("admin-property-management.fxml", session);
            AdminPropertiesController page = loaded.controller();
            return new CachedPage.LoadedPage(loaded.root(), page::refresh);
        }));
    }
    @FXML
    private void initialize() {
        Option.fill(kindFilter, List.of(PropertyKind.values()));
        Option.fill(layoutFilter, properties().stream().map(Property::getLayoutName).distinct().toList());
        Option.fill(ownerFilter, accounts(Role.LANDLORD));
        Option.fill(agentFilter, accounts(Role.AGENT));
        Option.fill(companyFilterCombo, companies());
        Option.fill(occupiedFilter, List.of("空置", "在租"));
        bindColumn(propertyColumn0, 0);
        bindColumn(propertyColumn1, 1);
        bindColumn(propertyColumn2, 2);
        bindColumn(propertyColumn3, 3);
        bindColumn(propertyColumn4, 4);
        bindColumn(propertyColumn5, 5);
        bindColumn(propertyColumn6, 6);
        propertyTable.getSelectionModel().selectedItemProperty().addListener((observable, old, current) -> {
            selected = current == null ? null : current.property();
            fillSelection();
        });
        keywordField.setOnAction(event -> handleSearch());
        pageNumberField.setOnAction(event -> handleJump());
        new WorkspaceShell(session, pageRoot, "房源管理", this::handleExport).install();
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
        areaMinField.clear();
        areaMaxField.clear();
        rentMinField.clear();
        rentMaxField.clear();
        Option.select(kindFilter, null);
        Option.select(layoutFilter, null);
        Option.select(ownerFilter, null);
        Option.select(agentFilter, null);
        Option.select(companyFilterCombo, null);
        Option.select(occupiedFilter, null);
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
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
        PropertyEditController.open(session, null, () -> session.navigator().back());
    }
    @FXML
    private void handleOpen() {
        if (selected != null) {
            PropertyDetailController.open(session, selected);
        }
    }
    @FXML
    private void handleEdit() {
        if (selected != null) {
            PropertyEditController.open(session, selected, () -> session.navigator().back());
        }
    }
    @FXML
    private void handleDelete() {
        try {
            if (selected == null || !Dialogs.confirm(session.stage(), "确认删除选中的资料？")) {
                return;
            }
            deleteProperty(selected.getUnitNo());
            selected = null;
            refresh();
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handleExport() {
        TableExporter.export(session, "房源管理", propertyTable);
    }
    private void refresh() {
        try {
            List<Property> all = houses();
            int max = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
            page = Math.clamp(page, 1, max);
            List<Property> rows = all.subList((page - 1) * PAGE_SIZE, Math.min(page * PAGE_SIZE, all.size()));
            String previous = selected == null ? null : selected.getUnitNo();
            List<Row> tableRows = rows.stream().map(this::toRow).toList();
            propertyTable.getItems().setAll(tableRows);
            if (!tableRows.isEmpty()) {
                propertyTable.getSelectionModel().selectFirst();
            }
            if (previous != null) {
                for (Row row : tableRows) {
                    if (row.property().getUnitNo().equals(previous)) {
                        propertyTable.getSelectionModel().select(row);
                    }
                }
            }
            Row current = propertyTable.getSelectionModel().getSelectedItem();
            selected = current == null ? null : current.property();
            fillSelection();
            pageInfoLabel.setText("共 " + all.size() + " 条 · " + page + " / " + max + " 页");
            previousPageButton.setDisable(page <= 1);
            nextPageButton.setDisable(page >= max);
            notice("");
            PictureView.visible(addButton, session.isAdmin());
            PictureView.visible(editButton, session.isAdmin());
            PictureView.visible(deleteButton, session.isAdmin());
        } catch (Exception failure) {
            notice(failure.getMessage());
        }
    }
    private static void bindColumn(TableColumn<Row, String> column, int index) {
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                index < cell.getValue().values().size() ? cell.getValue().values().get(index) : ""));
    }
    private void fillSelection() {
        if (selected == null) {
            DetailGrid.fill(selectionInfoGrid, "暂无符合条件的记录");
        } else {
            DetailGrid.fill(selectionInfoGrid,
                    "房东：" + contact(selected.getOwnerId())
                            + "\n受托中介：" + contact(selected.getAgentId())
                            + "\n租赁公司：" + companyName(selected.getAgentId()));
        }
        openButton.setDisable(selected == null);
        editButton.setDisable(selected == null);
        deleteButton.setDisable(selected == null);
    }
    private Row toRow(Property property) {
        return new Row(property, List.of(
                Objects.toString(property.getUnitNo(), ""),
                Objects.toString(property.getLocation(), ""),
                Objects.toString(property.getKind(), ""),
                Objects.toString(property.getLayoutName(), ""),
                property.getAreaM2() == null ? "" : property.getAreaM2().toPlainString(),
                property.getAskRent() == null ? "" : property.getAskRent().toPlainString(),
                property.isOccupied() ? "在租" : "空置"));
    }
    private List<Property> houses() {
        BigDecimal low = bound(areaMinField.getText());
        BigDecimal high = bound(areaMaxField.getText());
        BigDecimal rentLow = bound(rentMinField.getText());
        BigDecimal rentHigh = bound(rentMaxField.getText());
        if (low != null && high != null && low.compareTo(high) > 0
                || rentLow != null && rentHigh != null && rentLow.compareTo(rentHigh) > 0) {
            throw new IllegalArgumentException("范围最低值不能大于最高值");
        }
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        if ((start == null) != (end == null) || start != null && !start.isBefore(end)) {
            throw new IllegalArgumentException("请填写完整有效的租期");
        }
        PropertyKind kind = Option.value(kindFilter);
        String layout = Option.value(layoutFilter);
        Account owner = Option.value(ownerFilter);
        Account agent = Option.value(agentFilter);
        Company company = Option.value(companyFilterCombo);
        String occupied = Option.value(occupiedFilter);
        String keyword = keywordField.getText().trim();
        List<Application> applications = applications();
        return properties().reversed().stream()
                .filter(property -> (property.getUnitNo() + property.getLocation()
                        + party(property.getOwnerId()) + party(property.getAgentId())
                        + companyName(property.getAgentId())).contains(keyword))
                .filter(property -> kind == null || property.getKind() == kind)
                .filter(property -> layout == null || property.getLayoutName().equals(layout))
                .filter(property -> low == null || property.getAreaM2().compareTo(low) >= 0)
                .filter(property -> high == null || property.getAreaM2().compareTo(high) <= 0)
                .filter(property -> rentLow == null || property.getAskRent().compareTo(rentLow) >= 0)
                .filter(property -> rentHigh == null || property.getAskRent().compareTo(rentHigh) <= 0)
                .filter(property -> owner == null || property.getOwnerId() == owner.getAccountId())
                .filter(property -> agent == null || property.getAgentId() == agent.getAccountId())
                .filter(property -> company == null
                        || Objects.equals(agentCompanyNo(property.getAgentId()), company.getCompanyNo()))
                .filter(property -> occupied == null || property.isOccupied() == "在租".equals(occupied))
                .filter(property -> start == null || applications.stream().noneMatch(application ->
                        application.getUnitNo().equals(property.getUnitNo())
                                && application.getProgress() == Progress.LEASED
                                && start.isBefore(application.getEndOn())
                                && application.getStartOn().isBefore(end)))
                .toList();
    }
    private static BigDecimal bound(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(text.trim());
            if (value.signum() < 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException("面积和月租须为有效的非负数");
        }
    }
    private void notice(String message) {
        messageLabel.setText(message == null ? "" : message);
        PictureView.visible(messageLabel, message != null && !message.isBlank());
    }
    private String party(int accountId) {
        Account account = account(accountId);
        return account == null ? "未记录" : account.displayName() + "（" + accountId + "）";
    }
    private String contact(int accountId) {
        Account account = account(accountId);
        return account == null ? "未记录" : account.displayName() + " · " + Objects.toString(account.getPhone(), "");
    }
    private String companyName(int agentId) {
        Account agent = account(agentId);
        Company company = agent == null ? null : company(agent.getCompanyNo());
        return company == null ? "未记录" : company.getCompanyName();
    }
    private String agentCompanyNo(int agentId) {
        Account agent = account(agentId);
        return agent == null ? null : agent.getCompanyNo();
    }
    private List<Property> properties() {
        List<Property> properties = new ArrayList<>();
        String sql = "select * from v_property order by unit_no";
        try (Statement statement = session.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                properties.add(RowMappers.property(rs));
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return properties;
    }
    private List<Application> applications() {
        List<Application> applications = new ArrayList<>();
        String sql = "select * from v_application order by applied_at desc, app_id desc";
        try (Statement statement = session.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                applications.add(RowMappers.application(rs));
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return applications;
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
