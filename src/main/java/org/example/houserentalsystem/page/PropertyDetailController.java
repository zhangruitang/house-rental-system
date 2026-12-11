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
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.model.Facility;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.DetailGrid;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.PhotoGallery;
import org.example.houserentalsystem.ui.PictureView;
import org.example.houserentalsystem.ui.TextPager;
import org.example.houserentalsystem.util.Validators;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
public final class PropertyDetailController implements PageLoader.SessionAware {
    private AppSession session;
    private Property property;
    private PhotoGallery gallery;
    private List<byte[]> photos = List.of();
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
    private Button editButton;
    @FXML
    private Button deleteButton;
    @FXML
    private Button backButton;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session, Property property) {
        if (!canSee(session, property)) {
            throw new IllegalArgumentException("无权查看房源");
        }
        session.navigator().openChild("房源详情 · " + property.getUnitNo(), () -> {
            var loaded = PageLoader.load("property-details.fxml", session,
                    controller -> ((PropertyDetailController) controller).property = property);
            session.navigator().display(loaded.root());
        });
    }
    private static boolean canSee(AppSession session, Property property) {
        Role role = session.role();
        return role == Role.TENANT || role == Role.ADMIN
                || role == Role.LANDLORD && property.getOwnerId() == session.account().getAccountId()
                || role == Role.AGENT && property.getAgentId() == session.account().getAccountId();
    }
    @FXML
    private void initialize() {
        property = loadProperty(property.getUnitNo());
        if (!canSee(session, property)) {
            throw new IllegalArgumentException("无权查看房源");
        }
        shell().install();
        photos = photos(property.getUnitNo());
        gallery = new PhotoGallery(propertyPhotoView, photoStatusLabel, photoEmpty,
                previousPhotoButton, nextPhotoButton,
                new ToggleButton[]{thumbButton0, thumbButton1},
                new ImageView[]{thumbImage0, thumbImage1}, photoThumbnails, true);
        fillProperty();
        fillDescription();
        fillFacilities();
        fillTags();
        gallery.setPhotos(photos);
        boolean admin = session.isAdmin();
        PictureView.visible(editButton, admin);
        PictureView.visible(deleteButton, admin);
    }
    private WorkspaceShell shell() {
        String menu = switch (session.role()) {
            case TENANT -> "房源大厅";
            case LANDLORD -> "我的房产";
            case AGENT -> "受托房产";
            case ADMIN -> "房源管理";
        };
        return new WorkspaceShell(session, pageRoot, menu, this::handleExport);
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
    private void handleEdit() {
        PropertyEditController.open(session, property, () -> session.navigator().back());
    }
    @FXML
    private void handleDelete() {
        try {
            if (!Dialogs.confirm(session.stage(), "确认删除此房源？")) {
                return;
            }
            deleteProperty(property.getUnitNo());
            session.navigator().back();
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handleBack() {
        session.navigator().back();
    }
    @FXML
    private void handleExport() {
        Dialogs.info(session.stage(), "当前页面没有可以导出的表格");
    }
    private TextPager descriptionPager;
    private void fillProperty() {
        DetailGrid.fill(propertyInfoGrid, propertyText(property));
    }
    private void fillDescription() {
        String description = Objects.toString(property.getDescription(), "").strip();
        descriptionPager = new TextPager(descriptionLabel, descriptionPageLabel,
                descriptionPreviousButton, descriptionNextButton,
                description.isEmpty() ? "暂无房源介绍" : description, 4, 45, false);
        PictureView.visible(descriptionPageActions, descriptionPager.pageCount() > 1);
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
    private static String propertyText(Property property) {
        return "房产编号：" + property.getUnitNo()
                + "\n完整位置：" + property.getLocation()
                + "\n房产性质：" + property.getKind()
                + "\n户型：" + property.getLayoutName()
                + "\n建筑面积：" + property.getAreaM2() + " ㎡"
                + "\n月租：" + property.getAskRent() + " 元 / 月"
                + "\n当前出租：" + (property.isOccupied() ? "在租" : "空置");
    }
    private Property loadProperty(String unitNo) {
        Property loaded;
        String sql = "select * from v_property where unit_no = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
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
        attachFacilities(loaded);
        attachTags(loaded);
        return loaded;
    }
    private void attachFacilities(Property target) {
        EnumSet<Facility> facilities = EnumSet.noneOf(Facility.class);
        String sql = "select facility_code from property_facility where unit_no = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, target.getUnitNo());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    facilities.add(facility(rs.getInt(1)));
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        target.setFacilities(facilities);
    }
    private void attachTags(Property target) {
        List<String> tags = new ArrayList<>();
        String sql = "select tag from property_tag where unit_no = ? order by tag";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, target.getUnitNo());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tags.add(rs.getString(1));
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        target.setTags(tags);
    }
    private static Facility facility(int code) {
        Facility[] values = Facility.values();
        return code >= 1 && code <= values.length ? values[code - 1] : null;
    }
    List<byte[]> photos(String unitNo) {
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
    void deleteProperty(String unitNo) {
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
