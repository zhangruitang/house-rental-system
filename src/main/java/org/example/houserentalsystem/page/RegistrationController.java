package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.DirtyForm;
import org.example.houserentalsystem.ui.FormFeedback;
import org.example.houserentalsystem.ui.PhotoPicker;
import org.example.houserentalsystem.ui.PictureView;
import org.example.houserentalsystem.util.ImageTypes;
import org.example.houserentalsystem.util.PasswordUtil;
import org.example.houserentalsystem.util.Validators;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.Map;
public final class RegistrationController implements PageLoader.SessionAware {
    private AppSession session;
    private Role initialRole = Role.TENANT;
    private Runnable back = () -> { };
    private byte[] avatar;
    @FXML
    private StackPane pageRoot;
    @FXML
    private ComboBox<Role> roleCombo;
    @FXML
    private TextField loginNameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField idNoField;
    @FXML
    private ComboBox<String> sexCombo;
    @FXML
    private TextField phoneField;
    @FXML
    private ImageView avatarView;
    @FXML
    private Label photoStatusLabel;
    @FXML
    private Label messageLabel;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session, Role role, Runnable back) {
        var loaded = PageLoader.load("tenant-landlord-registration.fxml", session, controller -> {
            RegistrationController page = (RegistrationController) controller;
            page.initialRole = role == null ? Role.TENANT : role;
            page.back = back;
        });
        session.navigator().reset();
        session.navigator().clearShell();
        session.navigator().display(loaded.root());
    }
    @FXML
    private void initialize() {
        roleCombo.getItems().setAll(Role.TENANT, Role.LANDLORD);
        roleCombo.getSelectionModel().select(initialRole);
        sexCombo.getItems().setAll("男", "女");
        sexCombo.getSelectionModel().select("男");
        avatar = null;
        PictureView.show(avatarView, null, 180, 180);
        photoStatusLabel.setText("未选择头像");
        messageLabel.setText("");
        PictureView.visible(messageLabel, false);
        DirtyForm.watch(pageRoot, session);
    }
    @FXML
    private void handleChooseAvatar() {
        try {
            var images = PhotoPicker.pickImages(session.stage(), false);
            if (images.isEmpty()) {
                return;
            }
            avatar = images.getFirst();
            PictureView.show(avatarView, avatar, 180, 180);
            photoStatusLabel.setText("已选择头像");
            session.markDirty();
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handleRemoveAvatar() {
        avatar = null;
        PictureView.show(avatarView, null, 180, 180);
        photoStatusLabel.setText("未选择头像");
        session.markDirty();
    }
    @FXML
    private void handleSave() {
        try {
            if (!passwordField.getText().equals(confirmPasswordField.getText())) {
                throw new IllegalArgumentException("两次密码输入不一致");
            }
            Account form = new Account();
            form.setRole(roleCombo.getValue());
            form.setLoginName(loginNameField.getText());
            form.setFullName(fullNameField.getText());
            form.setIdNo(idNoField.getText());
            form.setSex(sexCombo.getValue());
            form.setPhone(phoneField.getText());
            register(form, passwordField.getText());
            session.clearDirty();
            back.run();
        } catch (Exception failure) {
            FormFeedback.show(messageLabel, failure, focusHints());
        }
    }
    @FXML
    private void handleReset() {
        if (!session.confirmDiscardChanges()) {
            return;
        }
        RegistrationController.open(session, roleCombo.getValue(), back);
    }
    @FXML
    private void handleBack() {
        if (session.confirmDiscardChanges()) {
            back.run();
        }
    }
    private Map<String, javafx.scene.control.Control> focusHints() {
        Map<String, javafx.scene.control.Control> hints = new LinkedHashMap<>();
        hints.put("两次", confirmPasswordField);
        hints.put("身份证", idNoField);
        hints.put("登录名", loginNameField);
        hints.put("密码", passwordField);
        hints.put("姓名", fullNameField);
        hints.put("电话", phoneField);
        hints.put("性别", sexCombo);
        return hints;
    }
    private void register(Account form, String plainPassword) {
        if (form.getRole() != Role.TENANT && form.getRole() != Role.LANDLORD) {
            throw new BusinessException("自助注册只开放租客和房东");
        }
        String error = Validators.loginName(form.getLoginName());
        if (error == null) {
            error = Validators.firstError(
                    Validators.text(form.getFullName(), "姓名", 80),
                    Validators.identity(form.getIdNo()),
                    Validators.sex(form.getSex()),
                    Validators.phone(form.getPhone()));
        }
        if (error == null) {
            error = Validators.password(form.getRole(), plainPassword);
        }
        if (error != null) {
            throw new BusinessException(error);
        }
        unique("select account_id from account where login_name = ?", form.getLoginName().trim(),
                0, "登录名已存在");
        unique("select account_id from person where id_no = ?", form.getIdNo(), 0, "身份证号已存在");
        Tx.run(session.connection(), () -> {
            String hash = PasswordUtil.hash(plainPassword);
            int accountId;
            try (CallableStatement cs = session.connection()
                    .prepareCall("{call usp_register_person(?, ?, ?, ?, ?, ?, ?, ?)}")) {
                cs.setString(1, form.getRole() == Role.TENANT ? "T" : "L");
                cs.setString(2, form.getLoginName().trim());
                cs.setString(3, hash);
                cs.setString(4, form.getIdNo());
                cs.setString(5, form.getFullName());
                cs.setString(6, form.getSex());
                cs.setString(7, form.getPhone());
                cs.registerOutParameter(8, Types.INTEGER);
                cs.execute();
                accountId = cs.getInt(8);
            }
            form.setAccountId(accountId);
            if (avatar != null) {
                insertAvatar(accountId, avatar);
            }
            return null;
        });
    }
    private void insertAvatar(int accountId, byte[] data) throws SQLException {
        int imageId;
        try (PreparedStatement ps = session.connection().prepareStatement(
                "insert into image (content, content_type) values (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setBytes(1, data);
            ps.setString(2, ImageTypes.of(data));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                imageId = keys.getInt(1);
            }
        }
        try (PreparedStatement ps = session.connection().prepareStatement(
                "update person set avatar_image_id = ? where account_id = ?")) {
            ps.setInt(1, imageId);
            ps.setInt(2, accountId);
            ps.executeUpdate();
        }
    }
    private void unique(String sql, String value, int excludeId, String message) {
        if (value == null) {
            return;
        }
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (rs.getInt(1) != excludeId) {
                        throw new BusinessException(message);
                    }
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
}
