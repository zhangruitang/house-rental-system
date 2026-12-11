package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.PageRoutes;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Company;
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
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
public final class RentalProcessController implements PageLoader.SessionAware {
    private AppSession session;
    private long appId;
    private Application application;
    private Property property;
    @FXML
    private GridPane pageRoot;
    @FXML
    private GridPane propertyInfo;
    @FXML
    private GridPane applicationInfo;
    @FXML
    private GridPane reviewInfo;
    @FXML
    private GridPane leaseInfo;
    @FXML
    private GridPane contactsInfo;
    @FXML
    private Button approveButton;
    @FXML
    private Button rejectButton;
    @FXML
    private Button chooseHouseButton;
    @FXML
    private Button backButton;
    @FXML
    private Label messageLabel;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session, long appId) {
        session.navigator().openChild("办理全览 · #" + appId, () -> {
            var loaded = PageLoader.load("rental-process-overview.fxml", session,
                    controller -> ((RentalProcessController) controller).appId = appId);
            session.navigator().display(loaded.root());
        });
    }
    @FXML
    private void initialize() {
        String menu = switch (session.role()) {
            case TENANT -> "我的租房";
            case LANDLORD -> "申请审核";
            case AGENT -> "成交登记";
            case ADMIN -> "房源管理";
        };
        new WorkspaceShell(session, pageRoot, menu, this::handleExport).install();
        render();
    }
    private void render() {
        application = loadApplication(appId);
        if (application == null || !visibleApplication(appId)) {
            throw new IllegalArgumentException("无权查看申请");
        }
        property = loadProperty(application.getUnitNo());
        fill();
        boolean pending = application.getProgress() == Progress.PENDING;
        boolean landlord = session.role() == Role.LANDLORD;
        PictureView.visible(approveButton, landlord && pending);
        PictureView.visible(rejectButton, landlord && pending);
        PictureView.visible(chooseHouseButton, session.role() == Role.TENANT
                && activeRentals(session.account().getAccountId()).isEmpty());
    }
    @FXML
    private void handleApprove() {
        decide(true);
    }
    @FXML
    private void handleReject() {
        decide(false);
    }
    @FXML
    private void handleChooseHouse() {
        PageRoutes.menu(session, "房源大厅");
    }
    @FXML
    private void handleBack() {
        session.navigator().back();
    }
    @FXML
    private void handleExport() {
        Dialogs.info(session.stage(), "当前页面没有可以导出的表格");
    }
    private void decide(boolean approve) {
        try {
            if (!Dialogs.confirm(session.stage(), approve ? "确认同意此申请？" : "确认拒绝此申请？")) {
                return;
            }
            reviewApplication(session.account().getAccountId(), application.getAppId(), approve);
            render();
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    private void fill() {
        Account agent = account(property.getAgentId());
        Company company = agent == null ? null : company(agent.getCompanyNo());
        DetailGrid.fill(propertyInfo, propertyText(property) + "\n租客：" + party(application.getTenantId()));
        DetailGrid.fill(applicationInfo, applicationText(application));
        DetailGrid.fill(reviewInfo, reviewText(application));
        DetailGrid.fill(leaseInfo, leaseText(application));
        DetailGrid.fill(contactsInfo,
                "租客：" + contact(application.getTenantId())
                        + "\n房东：" + contact(property.getOwnerId())
                        + "\n中介：" + contact(property.getAgentId())
                        + "\n公司：" + (company == null ? "未记录" : company.getCompanyName())
                        + "\n公司电话：" + (company == null ? "未记录" : company.getPhone()));
    }
    private boolean visibleApplication(long appId) {
        return visibleApplications().stream().anyMatch(item -> item.getAppId() == appId);
    }
    private List<Application> visibleApplications() {
        String sql = switch (session.role()) {
            case TENANT -> "select * from v_application where tenant_no = ? order by applied_at desc, app_id desc";
            case LANDLORD -> "select * from v_application where owner_id = ? order by applied_at desc, app_id desc";
            case AGENT -> "select * from v_application where (progress = N'已通过待成交' and agent_id = ?) "
                    + "or (progress = N'已成交' and recorded_by = ?) order by applied_at desc, app_id desc";
            case ADMIN -> "select * from v_application order by applied_at desc, app_id desc";
        };
        List<Application> applications = new ArrayList<>();
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            if (session.role() == Role.AGENT) {
                ps.setInt(1, session.account().getAccountId());
                ps.setInt(2, session.account().getAccountId());
            } else if (session.role() != Role.ADMIN) {
                ps.setInt(1, session.account().getAccountId());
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
        try (PreparedStatement ps = session.connection()
                .prepareStatement("select * from v_application where app_id = ?")) {
            ps.setLong(1, appId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? RowMappers.application(rs) : null;
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
    private Property loadProperty(String unitNo) {
        try (PreparedStatement ps = session.connection()
                .prepareStatement("select * from v_property where unit_no = ?")) {
            ps.setString(1, unitNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? RowMappers.property(rs) : null;
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
    private Account account(int accountId) {
        try (PreparedStatement ps = session.connection()
                .prepareStatement("select * from v_account_role where account_id = ?")) {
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
        try (PreparedStatement ps = session.connection()
                .prepareStatement("select * from company where company_no = ?")) {
            ps.setString(1, companyNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? RowMappers.company(rs) : null;
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
    private List<Application> activeRentals(int tenantId) {
        List<Application> applications = new ArrayList<>();
        String sql = "select * from v_application where (progress in (N'待审核', N'已通过待成交') "
                + "or (progress = N'已成交' and end_on > cast(getdate() as date))) and tenant_no = ? "
                + "order by applied_at desc, app_id desc";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setInt(1, tenantId);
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
    private void reviewApplication(int landlordId, long appId, boolean approve) {
        if (session.role() != Role.LANDLORD || session.account().getAccountId() != landlordId) {
            throw new BusinessException("不能替其他房东审核");
        }
        Tx.run(session.connection(), () -> {
            try (CallableStatement cs = session.connection()
                    .prepareCall("{call usp_review_application(?, ?, ?, ?)}")) {
                cs.setInt(1, landlordId);
                cs.setLong(2, appId);
                cs.setString(3, approve ? "A" : "R");
                cs.setNull(4, Types.NVARCHAR);
                cs.execute();
            }
            return null;
        });
    }
    private String party(int accountId) {
        Account account = account(accountId);
        return account == null ? "未记录" : account.displayName() + "（" + accountId + "）";
    }
    private String contact(int accountId) {
        Account account = account(accountId);
        return account == null ? "未记录" : account.displayName() + " · " + Objects.toString(account.getPhone(), "");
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
        LocalDate today = TimeUtil.today();
        return "成交月租：" + application.getDealRent() + " 元"
                + "\n经办人：" + party(application.getRecordedBy())
                + "\n登记时间：" + TimeUtil.dateTime(application.getRecordedAt())
                + "\n租期状态：" + (today.isBefore(application.getStartOn()) ? "待起租"
                : application.covers(today) ? "租住中" : "已结束");
    }
}
