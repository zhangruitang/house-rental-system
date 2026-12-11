package org.example.houserentalsystem.page;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.GridPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.CachedPage;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.TableExporter;
import org.example.houserentalsystem.WindowPolicy;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.DetailGrid;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.PictureView;
import org.example.houserentalsystem.util.TimeUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
public final class LeaseRegistrationController implements PageLoader.SessionAware {
    private static final int PAGE_SIZE = 8;
    private AppSession session;
    private int page = 1;
    private Object selected;
    @FXML
    private GridPane pageRoot;
    @FXML
    private TableView<Row> applicationTable;
    @FXML
    private TableColumn<Row, String> applicationColumn0;
    @FXML
    private TableColumn<Row, String> applicationColumn1;
    @FXML
    private TableColumn<Row, String> applicationColumn2;
    @FXML
    private TableColumn<Row, String> applicationColumn3;
    @FXML
    private GridPane selectionInfoGrid;
    @FXML
    private GridPane applicationInfoGrid;
    @FXML
    private GridPane reviewInfoGrid;
    @FXML
    private GridPane leaseInfoGrid;
    @FXML
    private Label messageLabel;
    @FXML
    private Button openButton;
    @FXML
    private Button recordButton;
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
        session.navigator().openRoot("成交登记", () ->
                CachedPage.show(session, "成交登记", () -> {
                    PageLoader.Loaded<LeaseRegistrationController> loaded =
                            PageLoader.load("agent-lease-registration.fxml", session);
                    LeaseRegistrationController page = loaded.controller();
                    return new CachedPage.LoadedPage(loaded.root(), page::refreshPage);
                }));
    }
    @FXML
    private void initialize() {
        new WorkspaceShell(session, pageRoot, "成交登记", this::handleExport).install();
        applicationTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, before, after) -> {
                    selected = after == null ? null : after.object();
                    updateSelection();
                });
        pageNumberField.setOnAction(event -> jumpButton.fire());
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
    private void handleOpen() {
        if (selected instanceof Application application) {
            RentalProcessController.open(session, application.getAppId());
        }
    }
    @FXML
    private void handleRecord() {
        try {
            if (!(selected instanceof Application application)) {
                return;
            }
            TextInputDialog dialog = new TextInputDialog(application.getQuotedRent().toPlainString());
            dialog.initOwner(session.stage());
            dialog.setTitle("登记成交");
            dialog.setHeaderText("填写成交月租");
            dialog.setContentText("成交月租（元 / 月）");
            WindowPolicy.lock(dialog);
            dialog.showAndWait().ifPresent(amount -> {
                recordLease(session.account().getAccountId(), application.getAppId(),
                        new BigDecimal(amount.trim()));
                refreshPage();
            });
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handleExport() {
        TableExporter.export(session, "成交登记", applicationTable);
    }
    void refreshPage() {
        try {
            List<Application> all = queueRecords();
            int max = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
            page = Math.clamp(page, 1, max);
            List<Application> pageRows = all.subList((page - 1) * PAGE_SIZE,
                    Math.min(page * PAGE_SIZE, all.size()));
            String previous = selected == null ? null : key(selected);
            List<Row> rows = pageRows.stream().map(this::toRow).toList();
            bindTable(rows);
            if (previous != null) {
                for (Row row : rows) {
                    if (key(row.object()).equals(previous)) {
                        applicationTable.getSelectionModel().select(row);
                        break;
                    }
                }
            }
            Row current = applicationTable.getSelectionModel().getSelectedItem();
            selected = current == null ? null : current.object();
            updateSelection();
            pageInfoLabel.setText("共 " + all.size() + " 条 · " + page + " / " + max + " 页");
            previousPageButton.setDisable(page <= 1);
            nextPageButton.setDisable(page >= max);
            notice("");
        } catch (Exception failure) {
            notice(failure.getMessage());
        }
    }
    private void bindTable(List<Row> rows) {
        List<TableColumn<Row, String>> columns = List.of(applicationColumn0, applicationColumn1,
                applicationColumn2, applicationColumn3);
        for (int i = 0; i < columns.size(); i++) {
            int index = i;
            columns.get(i).setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    index < cell.getValue().values().size() ? cell.getValue().values().get(index) : ""));
        }
        applicationTable.getItems().setAll(rows);
        if (!rows.isEmpty()) {
            applicationTable.getSelectionModel().selectFirst();
        }
    }
    private void updateSelection() {
        Application application = selected instanceof Application item
                ? loadApplication(item.getAppId()) : null;
        Property property = application == null ? null : loadProperty(application.getUnitNo());
        DetailGrid.fill(selectionInfoGrid, property == null ? "暂无办理记录" : propertyText(property));
        if (application == null) {
            DetailGrid.fill(applicationInfoGrid, "请选择申请");
            DetailGrid.fill(reviewInfoGrid, "暂无审核结果");
            DetailGrid.fill(leaseInfoGrid, "暂无成交记录");
        } else {
            Account tenant = account(application.getTenantId());
            DetailGrid.fill(applicationInfoGrid, "租客：" + party(application.getTenantId())
                    + "\n电话：" + (tenant == null ? "" : Objects.toString(tenant.getPhone(), ""))
                    + "\n" + applicationText(application));
            DetailGrid.fill(reviewInfoGrid, reviewText(application));
            DetailGrid.fill(leaseInfoGrid, leaseText(application));
        }
        boolean allowed = application != null && application.getProgress() == Progress.APPROVED;
        recordButton.setDisable(!allowed);
        openButton.setDisable(selected == null);
    }
    private Row toRow(Application application) {
        return row(application, "" + application.getAppId(), application.getUnitNo(),
                displayName(application.getTenantId()), application.getProgress().toString());
    }
    private List<Application> queueRecords() {
        return applicationsOfRole().stream()
                .sorted(Comparator.comparingInt(
                        application -> application.getProgress() == Progress.APPROVED ? 0 : 1))
                .toList();
    }
    private String displayName(int accountId) {
        Account account = account(accountId);
        return account == null ? "未记录" : account.displayName();
    }
    private String party(int accountId) {
        Account account = account(accountId);
        return account == null ? "未记录" : account.displayName() + "（" + accountId + "）";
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
        if (object instanceof Application application) {
            return "" + application.getAppId();
        }
        return Objects.toString(object, "");
    }
    private static String propertyText(Property property) {
        return "房产编号：" + property.getUnitNo()
                + "\n完整位置：" + property.getLocation()
                + "\n房产性质：" + property.getKind()
                + "\n户型：" + property.getLayoutName()
                + "\n建筑面积：" + property.getAreaM2() + " ㎡"
                + "\n月租：" + property.getAskRent() + " 元 / 月"
                + "\n当前出租：" + (property.isOccupied() ? "在租" : "空置");
    }
    private static String applicationText(Application application) {
        return "申请号：" + application.getAppId()
                + "\n申请时间：" + TimeUtil.dateTime(application.getAppliedAt())
                + "\n起租日：" + application.getStartOn()
                + "\n退租日：" + application.getEndOn()
                + "\n申请月租：" + application.getQuotedRent() + " 元";
    }
    private String reviewText(Application application) {
        return application.getReviewerId() == null ? "待审核"
                : "审核结果：" + (application.getProgress() == Progress.REJECTED ? "已拒绝" : "已通过")
                + "\n审核人：" + party(application.getReviewerId())
                + "\n审核时间：" + TimeUtil.dateTime(application.getReviewAt());
    }
    private String leaseText(Application application) {
        if (application.getRecordedBy() == null) {
            return "未成交";
        }
        return "成交月租：" + application.getDealRent() + " 元"
                + "\n经办人：" + party(application.getRecordedBy())
                + "\n登记时间：" + TimeUtil.dateTime(application.getRecordedAt())
                + "\n租期状态：" + (TimeUtil.today().isBefore(application.getStartOn()) ? "待起租"
                : application.covers(TimeUtil.today()) ? "租住中" : "已结束");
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
    private Application loadApplication(long appId) {
        String sql = "select * from v_application where app_id = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setLong(1, appId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? RowMappers.application(rs) : null;
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
    private Property loadProperty(String unitNo) {
        String sql = "select * from v_property where unit_no = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, unitNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? RowMappers.property(rs) : null;
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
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
    private void recordLease(int agentId, long appId, BigDecimal dealRent) {
        if (session.role() != Role.AGENT || session.account().getAccountId() != agentId) {
            throw new BusinessException("不能替其他中介登记");
        }
        if (dealRent == null || dealRent.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("成交月租必须大于 0");
        }
        Tx.run(session.connection(), () -> {
            try (CallableStatement cs = session.connection()
                    .prepareCall("{call usp_record_lease(?, ?, ?)}")) {
                cs.setInt(1, agentId);
                cs.setLong(2, appId);
                cs.setBigDecimal(3, dealRent.setScale(2, RoundingMode.HALF_UP));
                cs.execute();
            }
            return null;
        });
    }
}
