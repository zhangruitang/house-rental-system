package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Facility;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.PropertyKind;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.DirtyForm;
import org.example.houserentalsystem.ui.FormFeedback;
import org.example.houserentalsystem.ui.Option;
import org.example.houserentalsystem.ui.PhotoPicker;
import org.example.houserentalsystem.ui.PictureView;
import org.example.houserentalsystem.util.ImageTypes;
import org.example.houserentalsystem.util.Validators;
import java.io.ByteArrayInputStream;
import java.math.RoundingMode;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
public final class PropertyEditController implements PageLoader.SessionAware {
    private static final List<String> LAYOUTS = List.of("一室一厅", "两室一厅", "三室两厅", "两室两厅", "开放式");
    private AppSession session;
    private Property original;
    private Runnable back = () -> { };
    private List<Account> landlords = List.of();
    private List<Account> agents = List.of();
    private Account owner;
    private Account agent;
    private boolean ownerClearAllowed;
    private boolean agentClearAllowed;
    private List<byte[]> photos = new ArrayList<>();
    private int photoIndex;
    @FXML
    private GridPane pageRoot;
    @FXML
    private TitledPane photoPanel;
    @FXML
    private Button addPhotosButton;
    @FXML
    private ImageView propertyPhotoView;
    @FXML
    private Label photoPromptLabel;
    @FXML
    private HBox photoPageActions;
    @FXML
    private Button previousPhotoButton;
    @FXML
    private ToggleButton previewButton0;
    @FXML
    private ImageView previewImage0;
    @FXML
    private ToggleButton previewButton1;
    @FXML
    private ImageView previewImage1;
    @FXML
    private ToggleButton previewButton2;
    @FXML
    private ImageView previewImage2;
    @FXML
    private Button nextPhotoButton;
    @FXML
    private Label photoStatusLabel;
    @FXML
    private HBox photoEditActions;
    @FXML
    private Button coverButton;
    @FXML
    private Button removePhotoButton;
    @FXML
    private TitledPane propertyEntryPanel;
    @FXML
    private TextField unitNoField;
    @FXML
    private ComboBox<Option<PropertyKind>> kindCombo;
    @FXML
    private TextField locationField;
    @FXML
    private ComboBox<Option<String>> layoutCombo;
    @FXML
    private TextField areaField;
    @FXML
    private TextField rentField;
    @FXML
    private Button agentChoice;
    @FXML
    private TextField ownerIdNoField;
    @FXML
    private Button findOwnerButton;
    @FXML
    private Button ownerChoice;
    @FXML
    private CheckBox facilityOption0;
    @FXML
    private CheckBox facilityOption1;
    @FXML
    private CheckBox facilityOption2;
    @FXML
    private CheckBox facilityOption3;
    @FXML
    private CheckBox facilityOption4;
    @FXML
    private CheckBox facilityOption5;
    @FXML
    private CheckBox facilityOption6;
    @FXML
    private CheckBox facilityOption7;
    @FXML
    private CheckBox facilityOption8;
    @FXML
    private CheckBox facilityOption9;
    @FXML
    private CheckBox facilityOption10;
    @FXML
    private CheckBox facilityOption11;
    @FXML
    private TextField tagsField;
    @FXML
    private TextArea descriptionArea;
    @FXML
    private Label messageLabel;
    @FXML
    private Button saveButton;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session, Property original, Runnable back) {
        String title = original == null ? "录入房源" : "编辑房源 · " + original.getUnitNo();
        session.navigator().openChild(title, () -> {
            var loaded = PageLoader.load("property-create-edit.fxml", session, controller -> {
                PropertyEditController page = (PropertyEditController) controller;
                page.original = original;
                page.back = back;
            });
            session.navigator().display(loaded.root());
        });
    }
    public static void openRoot(AppSession session, Runnable fallbackBack) {
        var loaded = PageLoader.load("property-create-edit.fxml", session, controller -> {
            PropertyEditController page = (PropertyEditController) controller;
            page.original = null;
            page.back = () -> session.navigator().backOr(fallbackBack);
        });
        session.navigator().display(loaded.root());
    }
    @FXML
    private void initialize() {
        new WorkspaceShell(session, pageRoot,
                session.role() == Role.AGENT ? "录入房源" : "房源管理", this::handleExport).install();
        saveButton.setText(original == null ? "保存新房源" : "保存房源修改");
        Property property = original == null ? new Property() : loadProperty(original.getUnitNo());
        unitNoField.setText(Objects.toString(property.getUnitNo(), ""));
        unitNoField.setEditable(original == null);
        locationField.setText(Objects.toString(property.getLocation(), ""));
        descriptionArea.setText(Objects.toString(property.getDescription(), ""));
        areaField.setText(property.getAreaM2() == null ? "" : property.getAreaM2().toPlainString());
        rentField.setText(property.getAskRent() == null ? "" : property.getAskRent().toPlainString());
        tagsField.setText(String.join("，", property.getTags()));
        Option.fill(kindCombo, List.of(PropertyKind.values()));
        Option.select(kindCombo, property.getKind() == null ? PropertyKind.RESIDENTIAL : property.getKind());
        Option.fill(layoutCombo, LAYOUTS);
        Option.select(layoutCombo, property.getLayoutName() == null
                ? LAYOUTS.get(1) : property.getLayoutName());
        landlords = accounts(Role.LANDLORD);
        agents = accounts(Role.AGENT);
        owner = findAccount(landlords, property.getOwnerId());
        if (owner == null && property.getOwnerId() != 0) {
            owner = accountById(property.getOwnerId());
        }
        agent = session.role() == Role.AGENT
                ? session.account() : findAccount(agents, property.getAgentId());
        if (agent == null && property.getAgentId() != 0) {
            agent = accountById(property.getAgentId());
        }
        ownerClearAllowed = owner == null;
        agentClearAllowed = agent == null;
        updateChoice(ownerChoice, owner);
        updateChoice(agentChoice, agent);
        agentChoice.setDisable(session.role() == Role.AGENT);
        if (owner != null) {
            ownerIdNoField.setText(Objects.toString(owner.getIdNo(), ""));
        }
        Facility[] facilities = Facility.values();
        CheckBox[] options = facilityOptions();
        for (int i = 0; i < facilities.length; i++) {
            options[i].setSelected(property.getFacilities().contains(facilities[i]));
        }
        photos = new ArrayList<>(original == null ? List.<byte[]>of() : photos(property.getUnitNo()));
        photoIndex = 0;
        paintPhotos();
        messageLabel.setText("");
        PictureView.visible(messageLabel, false);
        DirtyForm.watch(pageRoot, session);
    }
    private CheckBox[] facilityOptions() {
        return new CheckBox[]{facilityOption0, facilityOption1, facilityOption2, facilityOption3,
                facilityOption4, facilityOption5, facilityOption6, facilityOption7,
                facilityOption8, facilityOption9, facilityOption10, facilityOption11};
    }
    private static void updateChoice(Button button, Account account) {
        button.setText(account == null ? "请选择" : account.toString());
    }
    @FXML
    private void handleChooseOwner() {
        ChoiceDialogController.Result result = ChoiceDialogController.choose(
                session.stage(), "选择房东", landlords, ownerClearAllowed);
        if (!result.confirmed()) {
            return;
        }
        owner = (Account) result.value();
        updateChoice(ownerChoice, owner);
        session.markDirty();
    }
    @FXML
    private void handleChooseAgent() {
        ChoiceDialogController.Result result = ChoiceDialogController.choose(
                session.stage(), "选择中介", agents, agentClearAllowed);
        if (!result.confirmed()) {
            return;
        }
        agent = (Account) result.value();
        updateChoice(agentChoice, agent);
        session.markDirty();
    }
    @FXML
    private void handleFindOwner() {
        try {
            Account found = accountByIdNo(ownerIdNoField.getText().strip());
            if (found == null || found.getRole() != Role.LANDLORD) {
                throw new IllegalArgumentException("未找到此身份证对应的房东");
            }
            owner = found;
            updateChoice(ownerChoice, owner);
            session.markDirty();
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handleAddPhotos() {
        try {
            List<byte[]> chosen = PhotoPicker.pickImages(session.stage(), true);
            if (chosen.isEmpty()) {
                return;
            }
            photos.addAll(chosen);
            photoIndex = photos.size() - 1;
            session.markDirty();
            paintPhotos();
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handlePreviousPhoto() {
        photoIndex--;
        paintPhotos();
    }
    @FXML
    private void handleNextPhoto() {
        photoIndex++;
        paintPhotos();
    }
    @FXML
    private void handlePreview0() {
        selectPreview(0);
    }
    @FXML
    private void handlePreview1() {
        selectPreview(1);
    }
    @FXML
    private void handlePreview2() {
        selectPreview(2);
    }
    private void selectPreview(int slot) {
        photoIndex = (photoIndex / 3) * 3 + slot;
        paintPhotos();
    }
    @FXML
    private void handleSetCover() {
        if (photos.isEmpty()) {
            return;
        }
        byte[] chosen = photos.remove(photoIndex);
        photos.addFirst(chosen);
        photoIndex = 0;
        session.markDirty();
        paintPhotos();
    }
    @FXML
    private void handleRemovePhoto() {
        if (photos.isEmpty()) {
            return;
        }
        photos.remove(photoIndex);
        session.markDirty();
        paintPhotos();
    }
    private void paintPhotos() {
        photoIndex = Math.clamp(photoIndex, 0, Math.max(0, photos.size() - 1));
        PictureView.show(propertyPhotoView, photos.isEmpty() ? null : photos.get(photoIndex), 160, 120);
        PictureView.visible(photoPromptLabel, photos.isEmpty());
        photoStatusLabel.setText(photos.isEmpty() ? "0 / 0"
                : (photoIndex + 1) + " / " + photos.size() + (photoIndex == 0 ? " · 封面" : ""));
        previousPhotoButton.setDisable(photoIndex == 0);
        nextPhotoButton.setDisable(photoIndex >= photos.size() - 1);
        coverButton.setDisable(photos.isEmpty() || photoIndex == 0);
        removePhotoButton.setDisable(photos.isEmpty());
        PictureView.visible(photoStatusLabel, true);
        PictureView.visible(photoPageActions, true);
        PictureView.visible(photoEditActions, !photos.isEmpty());
        PictureView.visible(coverButton, photos.size() > 1);
        int first = (photoIndex / 3) * 3;
        ToggleButton[] buttons = {previewButton0, previewButton1, previewButton2};
        ImageView[] images = {previewImage0, previewImage1, previewImage2};
        for (int i = 0; i < buttons.length; i++) {
            int at = first + i;
            boolean present = at < photos.size();
            PictureView.visible(buttons[i], true);
            buttons[i].setDisable(!present);
            images[i].setImage(present
                    ? new Image(new ByteArrayInputStream(photos.get(at)), 48, 36, true, true) : null);
            buttons[i].setSelected(present && at == photoIndex);
            buttons[i].setAccessibleText(present
                    ? "查看第 " + (at + 1) + " 张照片" + (at == photoIndex ? "，当前照片" : "")
                    : "暂无照片");
        }
    }
    @FXML
    private void handleSave() {
        saveButton.setDisable(true);
        try {
            boolean create = original == null;
            if (owner == null || agent == null) {
                throw new IllegalArgumentException("请选择房东和受托中介");
            }
            String layout = Option.value(layoutCombo);
            if (layout == null) {
                throw new IllegalArgumentException("请选择户型");
            }
            Property form = new Property();
            form.setUnitNo(unitNoField.getText().strip());
            form.setOwnerId(owner.getAccountId());
            form.setAgentId(agent.getAccountId());
            form.setLocation(locationField.getText().strip());
            form.setDescription(descriptionArea.getText().strip());
            form.setLayoutName(layout);
            form.setKind(Option.value(kindCombo));
            form.setAreaM2(FormFeedback.positiveDecimal(areaField.getText().strip(), "面积"));
            form.setAskRent(FormFeedback.positiveDecimal(rentField.getText().strip(), "月租"));
            EnumSet<Facility> chosen = EnumSet.noneOf(Facility.class);
            Facility[] facilities = Facility.values();
            CheckBox[] options = facilityOptions();
            for (int i = 0; i < facilities.length; i++) {
                if (options[i].isSelected()) {
                    chosen.add(facilities[i]);
                }
            }
            form.setFacilities(chosen);
            form.setTags(Validators.tags(tagsField.getText()));
            saveProperty(form, create, photos);
            session.clearDirty();
            back.run();
        } catch (Exception failure) {
            FormFeedback.show(messageLabel, failure, focusHints());
        } finally {
            saveButton.setDisable(false);
        }
    }
    @FXML
    private void handleReset() {
        if (!session.confirmDiscardChanges()) {
            return;
        }
        var loaded = PageLoader.load("property-create-edit.fxml", session, controller -> {
            PropertyEditController page = (PropertyEditController) controller;
            page.original = original;
            page.back = back;
        });
        session.navigator().display(loaded.root());
    }
    @FXML
    private void handleCancel() {
        if (session.confirmDiscardChanges()) {
            back.run();
        }
    }
    @FXML
    private void handleExport() {
        Dialogs.info(session.stage(), "当前页面没有可以导出的表格");
    }
    private Map<String, Control> focusHints() {
        Map<String, Control> hints = new LinkedHashMap<>();
        hints.put("房产编号", unitNoField);
        hints.put("位置", locationField);
        hints.put("户型", layoutCombo);
        hints.put("面积", areaField);
        hints.put("月租", rentField);
        hints.put("性质", kindCombo);
        hints.put("标签", tagsField);
        hints.put("房东", ownerChoice);
        hints.put("中介", agentChoice);
        hints.put("受托", agentChoice);
        return hints;
    }
    private void saveProperty(Property property, boolean create, List<byte[]> currentPhotos) {
        if (session.role() != Role.ADMIN && session.role() != Role.AGENT) {
            throw new BusinessException("当前角色无权执行此操作");
        }
        if (session.role() == Role.AGENT
                && (!create || property.getAgentId() != session.account().getAccountId())) {
            throw new BusinessException("中介只能录入本人受托房源");
        }
        String error = Validators.firstError(
                Validators.unitNo(property.getUnitNo()),
                Validators.text(property.getLocation(), "完整位置", 240),
                Validators.text(property.getLayoutName(), "户型", 50),
                Validators.positive(property.getAreaM2(), "面积"),
                Validators.positive(property.getAskRent(), "月租"),
                property.getKind() == null ? "请选择房产性质" : null);
        if (error != null) {
            throw new BusinessException(error);
        }
        Tx.run(session.connection(), () -> {
            try (CallableStatement cs = session.connection()
                    .prepareCall("{call usp_save_property(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)}")) {
                cs.setString(1, property.getUnitNo());
                cs.setInt(2, property.getOwnerId());
                cs.setInt(3, property.getAgentId());
                cs.setString(4, property.getLayoutName());
                cs.setBigDecimal(5, property.getAreaM2().setScale(2, RoundingMode.HALF_UP));
                cs.setString(6, property.getKind().getLabel());
                cs.setBigDecimal(7, property.getAskRent().setScale(2, RoundingMode.HALF_UP));
                cs.setString(8, property.getLocation());
                cs.setString(9, property.getDescription());
                cs.setBoolean(10, create);
                cs.execute();
            }
            saveFacilities(property.getUnitNo(), property.getFacilities());
            saveTags(property.getUnitNo(), property.getTags());
            savePhotos(property.getUnitNo(), currentPhotos);
            return null;
        });
    }
    private void saveFacilities(String unitNo, java.util.Set<Facility> facilities) throws SQLException {
        try (PreparedStatement ps = session.connection()
                .prepareStatement("delete from property_facility where unit_no = ?")) {
            ps.setString(1, unitNo);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = session.connection().prepareStatement(
                "insert into property_facility (unit_no, facility_code) values (?, ?)")) {
            for (Facility facility : facilities) {
                ps.setString(1, unitNo);
                ps.setInt(2, facility.ordinal() + 1);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
    private void saveTags(String unitNo, List<String> tags) throws SQLException {
        try (PreparedStatement ps = session.connection()
                .prepareStatement("delete from property_tag where unit_no = ?")) {
            ps.setString(1, unitNo);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = session.connection()
                .prepareStatement("insert into property_tag (unit_no, tag) values (?, ?)")) {
            for (String tag : tags) {
                ps.setString(1, unitNo);
                ps.setString(2, tag);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
    private void savePhotos(String unitNo, List<byte[]> currentPhotos) throws SQLException {
        List<Integer> existingIds = new ArrayList<>();
        List<byte[]> existingBytes = new ArrayList<>();
        String sql = "select p.image_id, i.content from property_photo p join image i on i.image_id = p.image_id "
                + "where p.unit_no = ? order by p.photo_no";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, unitNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    existingIds.add(rs.getInt(1));
                    existingBytes.add(rs.getBytes(2));
                }
            }
        }
        try (PreparedStatement ps = session.connection()
                .prepareStatement("delete from property_photo where unit_no = ?")) {
            ps.setString(1, unitNo);
            ps.executeUpdate();
        }
        int photoNo = 1;
        for (byte[] photo : currentPhotos) {
            int imageId = 0;
            for (int i = 0; i < existingBytes.size(); i++) {
                if (Arrays.equals(existingBytes.get(i), photo)) {
                    imageId = existingIds.get(i);
                    break;
                }
            }
            if (imageId == 0) {
                try (PreparedStatement ps = session.connection().prepareStatement(
                        "insert into image (content, content_type) values (?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setBytes(1, photo);
                    ps.setString(2, ImageTypes.of(photo));
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        imageId = keys.getInt(1);
                    }
                }
            }
            try (PreparedStatement ps = session.connection().prepareStatement(
                    "insert into property_photo (unit_no, photo_no, image_id, is_cover) values (?, ?, ?, ?)")) {
                ps.setString(1, unitNo);
                ps.setInt(2, photoNo);
                ps.setInt(3, imageId);
                ps.setBoolean(4, photoNo == 1);
                ps.executeUpdate();
            }
            photoNo++;
        }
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
    private static Account findAccount(List<Account> accounts, int accountId) {
        for (Account account : accounts) {
            if (account.getAccountId() == accountId) {
                return account;
            }
        }
        return null;
    }
    private Account accountById(int accountId) {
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
    private Account accountByIdNo(String idNo) {
        if (idNo == null || idNo.isBlank()) {
            return null;
        }
        String sql = "select * from v_account_role where id_no = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, idNo.strip());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? RowMappers.account(rs) : null;
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
}
