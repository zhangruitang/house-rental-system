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
import org.example.houserentalsystem.TableExporter;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.exception.BusinessException;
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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
public final class LandlordPropertiesController implements PageLoader.SessionAware {
    private static final int PAGE_SIZE = 8;
    private AppSession session;
    private int page = 1;
    private Object selected;
    private List<Application> workflows = List.of();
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
    private Button searchButton;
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
    private Button addButton;
    @FXML
    private Button openButton;
    @FXML
    private Button editButton;
    @FXML
    private Button deleteButton;
    @FXML
    private Button previousPageButton;
    @FXML
    private Label pageInfoLabel;
    @FXML
    private Button nextPageButton;
    @FXML
    private TextField pageNumberField;
    @FXML
    private Button jumpButton;
    private record Row(Object object, List<String> values) {
    }
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session) {
        session.navigator().openRoot("我的房产", () ->
                CachedPage.show(session, "我的房产", () -> {
                    PageLoader.Loaded<LandlordPropertiesController> loaded =
                            PageLoader.load("landlord-my-properties.fxml", session);
                    LandlordPropertiesController page = loaded.controller();
                    return new CachedPage.LoadedPage(loaded.root(), page::refreshPage);
                }));
    }
    @FXML
    private void initialize() {
        Option.fill(kindFilter, List.of(PropertyKind.values()));
        Option.fill(layoutFilter, properties().stream().map(Property::getLayoutName).distinct().toList());
        new WorkspaceShell(session, pageRoot, "我的房产", this::handleExport).install();
        propertyTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, before, after) -> {
                    selected = after == null ? null : after.object();
                    updateSelection();
                });
        keywordField.setOnAction(event -> searchButton.fire());
        pageNumberField.setOnAction(event -> jumpButton.fire());
        refreshPage();
    }
    @FXML
    private void handleSearch() {
        page = 1;
        selected = null;
        refreshPage();
    }
    @FXML
    private void handleReset() {
        keywordField.clear();
        areaMinField.clear();
        areaMaxField.clear();
        rentMinField.clear();
        rentMaxField.clear();
        kindFilter.getSelectionModel().selectFirst();
        layoutFilter.getSelectionModel().selectFirst();
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
        page = 1;
        selected = null;
        refreshPage();
    }
    @FXML
    private void handlePreviousPage() {
        page--;
        refreshPage();
    }
    @FXML
    private void handleNextPage() {
        page++;
        refreshPage();
    }
    @FXML
    private void handleJump() {
        try {
            int number = Integer.parseInt(pageNumberField.getText().trim());
            if (number < 1) {
                throw new NumberFormatException();
            }
            page = number;
            refreshPage();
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
        if (selected instanceof Application application) {
            RentalProcessController.open(session, application.getAppId());
        } else if (selected instanceof Property property) {
            PropertyDetailController.open(session, property);
        }
    }
    @FXML
    private void handleEdit() {
        if (selected instanceof Property property) {
            PropertyEditController.open(session, property, () -> session.navigator().back());
        }
    }
    @FXML
    private void handleDelete() {
        try {
            Object item = selected;
            if (item == null || !Dialogs.confirm(session.stage(), "确认删除选中的资料？")) {
                return;
            }
            if (item instanceof Property property) {
                deleteProperty(property.getUnitNo());
            }
            selected = null;
            refreshPage();
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handleExport() {
        TableExporter.export(session, "我的房产", propertyTable);
    }
    void refreshPage() {
        try {
            workflows = applicationsOfRole();
            List<Property> all = houses();
            int max = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
            page = Math.clamp(page, 1, max);
            List<Property> pageRows = all.subList((page - 1) * PAGE_SIZE, Math.min(page * PAGE_SIZE, all.size()));
            String previous = selected == null ? null : key(selected);
            List<Row> rows = pageRows.stream().map(this::toRow).toList();
            bindTable(rows);
            if (previous != null) {
                for (Row row : rows) {
                    if (key(row.object()).equals(previous)) {
                        propertyTable.getSelectionModel().select(row);
                        break;
                    }
                }
            }
            Row current = propertyTable.getSelectionModel().getSelectedItem();
            selected = current == null ? null : current.object();
            updateSelection();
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
    private void bindTable(List<Row> rows) {
        List<TableColumn<Row, String>> columns = List.of(propertyColumn0, propertyColumn1, propertyColumn2,
                propertyColumn3, propertyColumn4, propertyColumn5, propertyColumn6);
        for (int i = 0; i < columns.size(); i++) {
            int index = i;
            columns.get(i).setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    index < cell.getValue().values().size() ? cell.getValue().values().get(index) : ""));
        }
        propertyTable.getItems().setAll(rows);
        if (!rows.isEmpty()) {
            propertyTable.getSelectionModel().selectFirst();
        }
    }
    private void updateSelection() {
        if (selected instanceof Property property) {
            long total = workflows.stream()
                    .filter(item -> item.getUnitNo().equals(property.getUnitNo()))
                    .count();
            long pending = workflows.stream()
                    .filter(item -> item.getUnitNo().equals(property.getUnitNo())
                            && item.getProgress() == Progress.PENDING)
                    .count();
            DetailGrid.fill(selectionInfoGrid, "房东：" + contact(property.getOwnerId())
                    + "\n受托中介：" + contact(property.getAgentId())
                    + "\n租赁公司：" + companyName(property.getAgentId())
                    + (session.role() == Role.LANDLORD
                    ? "\n当前房产：申请 " + total + " 条 · 待审核 " + pending + " 条"
                    : ""));
        } else {
            DetailGrid.fill(selectionInfoGrid, "暂无符合条件的记录");
        }
        openButton.setDisable(selected == null);
        editButton.setDisable(selected == null);
        deleteButton.setDisable(selected == null);
    }
    private Row toRow(Property property) {
        switch (session.role()) {
            case LANDLORD:
                return row(property, property.getUnitNo(), property.getLocation(), property.getLayoutName(),
                        property.getAreaM2().toPlainString(), property.getAskRent().toPlainString(),
                        property.isOccupied() ? "在租" : "空置", "" + pendingCount(property.getUnitNo()));
            case AGENT:
                return row(property, property.getUnitNo(), property.getLocation(),
                        displayName(property.getOwnerId()), property.getLayoutName(),
                        property.getAreaM2().toPlainString(), property.getAskRent().toPlainString(),
                        property.isOccupied() ? "在租" : "空置");
            default:
                return row(property, property.getUnitNo(), property.getLocation(), property.getKind().toString(),
                        property.getLayoutName(), property.getAreaM2().toPlainString(),
                        property.getAskRent().toPlainString(), property.isOccupied() ? "在租" : "空置");
        }
    }
    private long pendingCount(String unitNo) {
        return workflows.stream()
                .filter(item -> item.getUnitNo().equals(unitNo) && item.getProgress() == Progress.PENDING)
                .count();
    }
    private String displayName(int accountId) {
        Account account = account(accountId);
        return account == null ? "未记录" : account.displayName();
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
    private void notice(String message) {
        String text = Objects.toString(message, "");
        messageLabel.setText(text);
        PictureView.visible(messageLabel, !text.isBlank());
    }
    private static Row row(Object object, String... values) {
        return new Row(object, Arrays.stream(values).map(value -> Objects.toString(value, "")).toList());
    }
    private static String key(Object object) {
        if (object instanceof Property property) {
            return property.getUnitNo();
        }
        if (object instanceof Application application) {
            return "" + application.getAppId();
        }
        if (object instanceof Account account) {
            return "" + account.getAccountId();
        }
        if (object instanceof Company company) {
            return company.getCompanyNo();
        }
        return Objects.toString(object, "");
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
        boolean admin = session.role() == Role.ADMIN;
        String keyword = keywordField.getText().trim();
        List<Application> applications = applications();
        return properties().reversed().stream()
                .filter(this::canSee)
                .filter(property -> (property.getUnitNo() + property.getLocation()
                        + (admin ? party(property.getOwnerId()) + party(property.getAgentId())
                        + companyName(property.getAgentId()) : "")).contains(keyword))
                .filter(property -> kind == null || property.getKind() == kind)
                .filter(property -> layout == null || property.getLayoutName().equals(layout))
                .filter(property -> low == null || property.getAreaM2().compareTo(low) >= 0)
                .filter(property -> high == null || property.getAreaM2().compareTo(high) <= 0)
                .filter(property -> rentLow == null || property.getAskRent().compareTo(rentLow) >= 0)
                .filter(property -> rentHigh == null || property.getAskRent().compareTo(rentHigh) <= 0)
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
    private boolean canSee(Property property) {
        Role role = session.role();
        return role == Role.TENANT || role == Role.ADMIN
                || role == Role.LANDLORD && property.getOwnerId() == session.account().getAccountId()
                || role == Role.AGENT && property.getAgentId() == session.account().getAccountId();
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
        return applications("select * from v_application order by applied_at desc, app_id desc", true);
    }
    private List<Application> applicationsOfRole() {
        return switch (session.role()) {
            case TENANT -> applications(
                    "select * from v_application where tenant_no = ? order by applied_at desc, app_id desc", false);
            case LANDLORD -> applications(
                    "select * from v_application where owner_id = ? order by applied_at desc, app_id desc", false);
            case AGENT -> applications(
                    "select * from v_application where (progress = N'已通过待成交' and agent_id = ?) "
                            + "or (progress = N'已成交' and recorded_by = ?) "
                            + "order by applied_at desc, app_id desc", false);
            case ADMIN -> applications(
                    "select * from v_application order by applied_at desc, app_id desc", true);
        };
    }
    private List<Application> applications(String sql, boolean noAccountParam) {
        List<Application> applications = new ArrayList<>();
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            if (!noAccountParam) {
                int accountId = session.account().getAccountId();
                ps.setInt(1, accountId);
                if (session.role() == Role.AGENT) {
                    ps.setInt(2, accountId);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    applications.add(RowMappers.application(rs));
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return applications;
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
