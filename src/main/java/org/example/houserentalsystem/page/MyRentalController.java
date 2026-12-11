package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.PageRoutes;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Facility;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.DetailGrid;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.PhotoGallery;
import org.example.houserentalsystem.ui.PictureView;
import org.example.houserentalsystem.ui.TextPager;
import org.example.houserentalsystem.util.TimeUtil;
import org.example.houserentalsystem.util.Validators;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
public final class MyRentalController implements PageLoader.SessionAware {
    private AppSession session;
    private long appId;
    private Application application;
    private Property property;
    private PhotoGallery gallery;
    private TextPager descriptionPager;
    @FXML
    private GridPane pageRoot;
    @FXML
    private ImageView propertyPhotoView;
    @FXML
    private Label photoStatusLabel;
    @FXML
    private Label photoEmpty;
    @FXML
    private Button previousPhotoButton;
    @FXML
    private Button nextPhotoButton;
    @FXML
    private ToggleButton thumbButton0;
    @FXML
    private ToggleButton thumbButton1;
    @FXML
    private ImageView thumbImage0;
    @FXML
    private ImageView thumbImage1;
    @FXML
    private GridPane photoThumbnails;
    @FXML
    private GridPane propertyInfoGrid;
    @FXML
    private Label descriptionLabel;
    @FXML
    private Label descriptionPageLabel;
    @FXML
    private HBox descriptionPageActions;
    @FXML
    private Button descriptionPreviousButton;
    @FXML
    private Button descriptionNextButton;
    @FXML
    private Label facilityValue0;
    @FXML
    private Label facilityValue1;
    @FXML
    private Label facilityValue2;
    @FXML
    private Label facilityValue3;
    @FXML
    private Label facilityValue4;
    @FXML
    private Label facilityValue5;
    @FXML
    private Label facilityValue6;
    @FXML
    private Label facilityValue7;
    @FXML
    private Label facilityValue8;
    @FXML
    private Label facilityValue9;
    @FXML
    private Label facilityValue10;
    @FXML
    private Label facilityValue11;
    @FXML
    private VBox facilityCell0;
    @FXML
    private VBox facilityCell1;
    @FXML
    private VBox facilityCell2;
    @FXML
    private VBox facilityCell3;
    @FXML
    private VBox facilityCell4;
    @FXML
    private VBox facilityCell5;
    @FXML
    private VBox facilityCell6;
    @FXML
    private VBox facilityCell7;
    @FXML
    private VBox facilityCell8;
    @FXML
    private VBox facilityCell9;
    @FXML
    private VBox facilityCell10;
    @FXML
    private VBox facilityCell11;
    @FXML
    private Label tagChip0;
    @FXML
    private Label tagChip1;
    @FXML
    private Label tagChip2;
    @FXML
    private Label tagChip3;
    @FXML
    private Label tagChip4;
    @FXML
    private Label tagChip5;
    @FXML
    private Label tagEmpty;
    @FXML
    private GridPane rentalPropertyInfo;
    @FXML
    private GridPane rentalApplicationInfo;
    @FXML
    private GridPane rentalReviewInfo;
    @FXML
    private GridPane rentalLeaseInfo;
    @FXML
    private GridPane rentalContactsInfo;
    @FXML
    private Button cancelApplicationButton;
    @FXML
    private Button backButton;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session, long appId) {
        Application application = loadApplication(session, appId);
        String title = "我的租房 · " + application.getProgress();
        session.navigator().openRoot(title, () -> {
            var loaded = PageLoader.load("tenant-my-rental.fxml", session,
                    controller -> ((MyRentalController) controller).appId = appId);
            session.navigator().display(loaded.root());
        });
    }
    public static Application findCurrentRental(AppSession session, int tenantId) {
        List<Application> applications = applicationsOfTenant(session, tenantId);
        LocalDate today = TimeUtil.today();
        for (Application application : applications) {
            if (application.isActiveLease(today)) {
                return application;
            }
        }
        for (Application application : applications) {
            if (application.getProgress() == Progress.PENDING
                    || application.getProgress() == Progress.APPROVED
                    || application.getProgress() == Progress.LEASED
                    && application.getEndOn() != null
                    && application.getEndOn().isAfter(today)) {
                return application;
            }
        }
        return null;
    }
    @FXML
    private void initialize() {
        application = loadApplication(session, appId);
        if (application.getTenantId() != session.account().getAccountId()) {
            throw new IllegalArgumentException("无权查看申请");
        }
        property = loadProperty(application.getUnitNo());
        shell().install();
        gallery = new PhotoGallery(propertyPhotoView, photoStatusLabel, photoEmpty,
                previousPhotoButton, nextPhotoButton,
                new ToggleButton[]{thumbButton0, thumbButton1},
                new ImageView[]{thumbImage0, thumbImage1}, photoThumbnails, true);
        fillDetail();
        fillReview();
        PictureView.visible(cancelApplicationButton,
                session.role() == Role.TENANT && application.getProgress() == Progress.PENDING);
    }
    private WorkspaceShell shell() {
        return new WorkspaceShell(session, pageRoot, "我的租房", this::handleExport);
    }
    @FXML
    private void handlePreviousPhoto() {
        gallery.previous();
    }
    @FXML
    private void handleNextPhoto() {
        gallery.next();
    }
    @FXML
    private void handleThumbnail0() {
        gallery.selectThumbnail(0);
    }
    @FXML
    private void handleThumbnail1() {
        gallery.selectThumbnail(1);
    }
    @FXML
    private void handleDescriptionPrevious() {
        descriptionPager.previous();
    }
    @FXML
    private void handleDescriptionNext() {
        descriptionPager.next();
    }
    @FXML
    private void handleCancelApplication() {
        try {
            if (!Dialogs.confirm(session.stage(),
                    "确认撤销房源 " + application.getUnitNo() + " 的申请？撤销后可重新申请房源。")) {
                return;
            }
            try {
                cancelApplication(session.account().getAccountId(), application.getAppId());
            } catch (Exception failure) {
                PageRoutes.menu(session, "我的租房");
                throw failure;
            }
            PageRoutes.menu(session, "我的租房");
            Dialogs.info(session.stage(), "申请已撤销，可返回房源大厅重新选择房源。");
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handleBack() {
        PageRoutes.menu(session, "房源大厅");
    }
    @FXML
    private void handleExport() {
        Dialogs.info(session.stage(), "当前页面没有可以导出的表格");
    }
    private void fillDetail() {
        DetailGrid.fill(propertyInfoGrid, propertyText(property));
        List<byte[]> photos = photos(property.getUnitNo());
        gallery.setPhotos(photos);
        String description = Objects.toString(property.getDescription(), "").strip();
        descriptionPager = new TextPager(descriptionLabel, descriptionPageLabel,
                descriptionPreviousButton, descriptionNextButton,
                description.isEmpty() ? "暂无房源介绍" : description, 3, 45, false);
        PictureView.visible(descriptionPageActions, descriptionPager.pageCount() > 1);
        fillFacilities();
        fillTags();
    }
    private void fillFacilities() {
        Label[] values = {facilityValue0, facilityValue1, facilityValue2, facilityValue3,
                facilityValue4, facilityValue5, facilityValue6, facilityValue7,
                facilityValue8, facilityValue9, facilityValue10, facilityValue11};
        VBox[] cells = {facilityCell0, facilityCell1, facilityCell2, facilityCell3,
                facilityCell4, facilityCell5, facilityCell6, facilityCell7,
                facilityCell8, facilityCell9, facilityCell10, facilityCell11};
        Facility[] facilities = Facility.values();
        for (int i = 0; i < facilities.length; i++) {
            boolean present = property.getFacilities().contains(facilities[i]);
            values[i].setText(present ? "有" : "无");
            cells[i].setAccessibleText(facilities[i] + "：" + (present ? "有" : "无"));
        }
    }
    private void fillTags() {
        List<String> tags = property.getTags();
        Label[] chips = {tagChip0, tagChip1, tagChip2, tagChip3, tagChip4, tagChip5};
        for (int i = 0; i < Validators.MAX_TAGS; i++) {
            boolean present = i < tags.size();
            PictureView.visible(chips[i], present);
            chips[i].setText(present ? tags.get(i) : "标签");
            if (present) {
                chips[i].setAccessibleText("标签 " + tags.get(i));
            }
        }
        PictureView.visible(tagEmpty, tags.isEmpty());
    }
    private void fillReview() {
        Account agent = account(property.getAgentId());
        Company company = agent == null ? null : company(agent.getCompanyNo());
        DetailGrid.fill(rentalPropertyInfo, propertyText(property) + "\n租客：" + party(application.getTenantId()));
        DetailGrid.fill(rentalApplicationInfo, applicationText(application));
        DetailGrid.fill(rentalReviewInfo, reviewText(application));
        DetailGrid.fill(rentalLeaseInfo, leaseText(application));
        DetailGrid.fill(rentalContactsInfo,
                "租客：" + contact(application.getTenantId())
                        + "\n房东：" + contact(property.getOwnerId())
                        + "\n中介：" + contact(property.getAgentId())
                        + "\n公司：" + (company == null ? "未记录" : company.getCompanyName())
                        + "\n公司电话：" + (company == null ? "未记录" : company.getPhone()));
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
    private String party(int accountId) {
        Account account = account(accountId);
        return account == null ? "未记录" : account.displayName() + "（" + accountId + "）";
    }
    private String contact(int accountId) {
        Account account = account(accountId);
        return account == null ? "未记录" : account.displayName() + " · " + Objects.toString(account.getPhone(), "");
    }
    private static Application loadApplication(AppSession session, long appId) {
        List<Application> applications = applications(session,
                "select * from v_application where app_id = ?", appId);
        return applications.isEmpty() ? null : applications.getFirst();
    }
    private static List<Application> applicationsOfTenant(AppSession session, int tenantId) {
        return applications(session,
                "select * from v_application where tenant_no = ? order by applied_at desc, app_id desc",
                tenantId);
    }
    private static List<Application> applications(AppSession session, String sql, Object... params) {
        List<Application> applications = new ArrayList<>();
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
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
    private Property loadProperty(String unitNo) {
        Property loaded;
        try (PreparedStatement ps = session.connection()
                .prepareStatement("select * from v_property where unit_no = ?")) {
            ps.setString(1, unitNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("房源不存在");
                }
                loaded = RowMappers.property(rs);
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        EnumSet<Facility> facilities = EnumSet.noneOf(Facility.class);
        try (PreparedStatement ps = session.connection()
                .prepareStatement("select facility_code from property_facility where unit_no = ?")) {
            ps.setString(1, unitNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Facility[] values = Facility.values();
                    int code = rs.getInt(1);
                    if (code >= 1 && code <= values.length) {
                        facilities.add(values[code - 1]);
                    }
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        loaded.setFacilities(facilities);
        List<String> tags = new ArrayList<>();
        try (PreparedStatement ps = session.connection()
                .prepareStatement("select tag from property_tag where unit_no = ? order by tag")) {
            ps.setString(1, unitNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tags.add(rs.getString(1));
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        loaded.setTags(tags);
        return loaded;
    }
    private List<byte[]> photos(String unitNo) {
        List<byte[]> photos = new ArrayList<>();
        String sql = "select i.content from property_photo p join image i on i.image_id = p.image_id "
                + "where p.unit_no = ? order by p.is_cover desc, p.photo_no";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, unitNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    photos.add(rs.getBytes(1));
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return photos;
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
    private void cancelApplication(int tenantId, long appId) {
        if (session.role() != Role.TENANT || session.account().getAccountId() != tenantId) {
            throw new BusinessException("只能撤销本人提交的申请");
        }
        Tx.run(session.connection(), () -> {
            String sql = "delete a from application a with (updlock, holdlock) "
                    + "where a.app_id = ? and a.tenant_no = ? "
                    + "and not exists (select 1 from review r with (updlock, holdlock) where r.app_id = a.app_id) "
                    + "and not exists (select 1 from lease l where l.app_id = a.app_id)";
            try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
                ps.setLong(1, appId);
                ps.setInt(2, tenantId);
                if (ps.executeUpdate() != 1) {
                    throw new BusinessException("申请已被处理、已撤销或不属于您，请刷新后查看");
                }
            }
            return null;
        });
    }
}
