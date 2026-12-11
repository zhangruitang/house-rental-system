package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.PageRoutes;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.util.PasswordUtil;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
public final class LoginController implements PageLoader.SessionAware {
    private AppSession session;
    @FXML
    private StackPane pageRoot;
    @FXML
    private ComboBox<Role> roleCombo;
    @FXML
    private TextField loginNameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label messageLabel;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session) {
        var loaded = PageLoader.load("account-login.fxml", session);
        session.navigator().reset();
        session.navigator().clearShell();
        session.navigator().display(loaded.root());
    }
    @FXML
    private void initialize() {
        roleCombo.getItems().setAll(Role.values());
        roleCombo.getSelectionModel().select(Role.TENANT);
    }
    @FXML
    private void handleLogin() {
        try {
            Account account = authenticate(loginNameField.getText(), passwordField.getText());
            if (account.getRole() != roleCombo.getValue()) {
                throw new IllegalArgumentException("账户、密码或角色不匹配");
            }
            session.signIn(account, avatar(account.getAccountId()));
            PageRoutes.menu(session, firstMenu(account.getRole()));
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    @FXML
    private void handleReset() {
        LoginController.open(session);
    }
    @FXML
    private void handleBack() {
        PageRoutes.home(session);
    }
    private Account authenticate(String loginName, String plainPassword) {
        String sql = "select account_id, login_name, password_hash, role_name, id_no, full_name, sex, phone, staff_no, company_no "
                + "from v_account_role where login_name = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, loginName == null ? "" : loginName.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !PasswordUtil.verify(plainPassword, rs.getString("password_hash"))) {
                    throw new BusinessException("登录名或密码不正确");
                }
                return RowMappers.account(rs);
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
    private byte[] avatar(int accountId) {
        String sql = "select i.content from person p join image i on i.image_id = p.avatar_image_id where p.account_id = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBytes(1) : null;
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
    private static String firstMenu(Role role) {
        return switch (role) {
            case TENANT -> "房源大厅";
            case LANDLORD -> "我的房产";
            case AGENT -> "受托房产";
            case ADMIN -> "房源管理";
        };
    }
}
