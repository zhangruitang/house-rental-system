package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
public final class PersonEditController implements PageLoader.SessionAware {
    private AppSession session;
    private Account original;
    private Role role;
    private Runnable back = () -> { };
    private Company selectedCompany;
    private byte[] avatar;
    @FXML
    private GridPane pageRoot;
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
    private TextField staffNoField;
    @FXML
    private Button companyChoice;
    @FXML
    private ImageView avatarView;
    @FXML
    private Label photoStatusLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private Button saveButton;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session, Account original, Role role, Runnable back) {
        String title = original == null ? "新增" + role : "编辑资料 · " + original.displayName();
        session.navigator().openChild(title, () -> {
            var loaded = PageLoader.load("admin-person-create-edit.fxml", session, controller -> {
                PersonEditController page = (PersonEditController) controller;
                page.original = original;
                page.role = role;
                page.back = back;
            });
            session.navigator().display(loaded.root());
        });
    }
    @FXML
    private void initialize() {
        new WorkspaceShell(session, pageRoot, "基础资料维护", this::handleExport).install();
        saveButton.setText("保存人员资料");
        Account account = original == null ? new Account() : original;
        account.setRole(role);
        roleCombo.getItems().setAll(List.of(role));
        roleCombo.getSelectionModel().select(role);
        roleCombo.setDisable(true);
        sexCombo.getItems().setAll("男", "女");
        sexCombo.getSelectionModel().select(account.getSex() == null ? "男" : account.getSex());
        loginNameField.setText(Objects.toString(account.getLoginName(), ""));
        fullNameField.setText(Objects.toString(account.getFullName(), ""));
        idNoField.setText(Objects.toString(account.getIdNo(), ""));
        phoneField.setText(Objects.toString(account.getPhone(), ""));
        staffNoField.setText(Objects.toString(account.getStaffNo(), ""));
        selectedCompany = account.getCompanyNo() == null ? null : company(account.getCompanyNo());
        updateCompanyChoice();
        companyChoice.setOnAction(event -> chooseCompany());
        fieldVisible(staffNoField, role == Role.AGENT);
        fieldVisible(companyChoice, role == Role.AGENT);
        avatar = original == null ? null : avatar(account.getAccountId());
        PictureView.show(avatarView, avatar, 180, 180);
        photoStatusLabel.setText(avatar == null ? "未选择头像" : "已选择头像");
        messageLabel.setText("");
        PictureView.visible(messageLabel, false);
        DirtyForm.watch(pageRoot, session);
    }
    private static void fieldVisible(Node control, boolean yes) {
        Integer column = GridPane.getColumnIndex(control);
        Integer row = GridPane.getRowIndex(control);
        Node parent = control.getParent();
        if (!(parent instanceof GridPane grid) || column == null) {
            PictureView.visible(control, yes);
            return;
        }
        for (Node node : grid.getChildren()) {
            Integer nodeColumn = GridPane.getColumnIndex(node);
            if (Objects.equals(GridPane.getRowIndex(node), row)
                    && (Objects.equals(nodeColumn, column) || Objects.equals(nodeColumn, column - 1))) {
                PictureView.visible(node, yes);
            }
        }
    }
    private void updateCompanyChoice() {
        companyChoice.setText(selectedCompany == null ? "请选择" : selectedCompany.getCompanyName());
    }
    private void chooseCompany() {
        ChoiceDialogController.Result result = ChoiceDialogController.choose(
                session.stage(), "选择租赁公司", companies(), true);
        if (!result.confirmed()) {
            return;
        }
        selectedCompany = (Company) result.value();
        updateCompanyChoice();
        session.markDirty();
    }
    @FXML
    private void handleChooseAvatar() {
        try {
            List<byte[]> images = PhotoPicker.pickImages(session.stage(), false);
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
        saveButton.setDisable(true);
        try {
            String password = passwordField.getText().strip();
            String confirm = confirmPasswordField.getText().strip();
            if (!password.equals(confirm)) {
                throw new BusinessException("两次密码输入不一致");
            }
            boolean create = original == null;
            Account form = new Account();
            form.setAccountId(create ? 0 : original.getAccountId());
            form.setRole(role);
            form.setLoginName(loginNameField.getText().strip());
            form.setFullName(fullNameField.getText().strip());
            form.setIdNo(idNoField.getText().strip());
            form.setSex(sexCombo.getValue());
            form.setPhone(phoneField.getText().strip());
            form.setStaffNo(role == Role.AGENT ? staffNoField.getText().strip() : null);
            form.setCompanyNo(role == Role.AGENT && selectedCompany != null
                    ? selectedCompany.getCompanyNo() : null);
            savePerson(form, password, create);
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
        var loaded = PageLoader.load("admin-person-create-edit.fxml", session, controller -> {
            PersonEditController page = (PersonEditController) controller;
            page.original = original;
            page.role = role;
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
        hints.put("两次", confirmPasswordField);
        hints.put("身份证", idNoField);
        hints.put("登录名", loginNameField);
        hints.put("密码", passwordField);
        hints.put("姓名", fullNameField);
        hints.put("电话", phoneField);
        hints.put("中介", staffNoField);
        hints.put("性别", sexCombo);
        hints.put("公司", companyChoice);
        return hints;
    }
    private void savePerson(Account form, String plainPassword, boolean create) {
        if (!session.isAdmin()) {
            throw new BusinessException("当前角色无权执行此操作");
        }
        String error = Validators.loginName(form.getLoginName());
        if (error == null && form.getRole() != Role.ADMIN) {
            error = Validators.firstError(
                    Validators.text(form.getFullName(), "姓名", 80),
                    Validators.identity(form.getIdNo()),
                    Validators.sex(form.getSex()),
                    Validators.phone(form.getPhone()));
        }
        if (error == null && form.getRole() == Role.AGENT) {
            error = Validators.firstError(
                    Validators.staffNo(form.getStaffNo()),
                    form.getCompanyNo() == null ? "请选择所属租赁公司"
                            : company(form.getCompanyNo()) == null ? "所属租赁公司不存在" : null);
        }
        if (error == null && (create || plainPassword != null && !plainPassword.isBlank())) {
            error = Validators.password(form.getRole(), plainPassword);
        }
        if (error != null) {
            throw new BusinessException(error);
        }
        int accountId = form.getAccountId();
        unique("select account_id from account where login_name = ?",
                form.getLoginName().strip(), accountId, "登录名已存在");
        if (form.getRole() != Role.ADMIN && form.getIdNo() != null) {
            unique("select account_id from person where id_no = ?",
                    form.getIdNo(), accountId, "身份证号已存在");
        }
        if (form.getRole() == Role.AGENT) {
            unique("select account_id from agent where staff_no = ?",
                    form.getStaffNo(), accountId, "中介人员编号已存在");
        }
        Tx.run(session.connection(), () -> {
            String hash = plainPassword == null || plainPassword.isBlank()
                    ? null : PasswordUtil.hash(plainPassword);
            if (create) {
                int id;
                if (form.getRole() == Role.TENANT || form.getRole() == Role.LANDLORD) {
                    try (CallableStatement cs = session.connection()
                            .prepareCall("{call usp_register_person(?, ?, ?, ?, ?, ?, ?, ?)}")) {
                        cs.setString(1, form.getRole() == Role.TENANT ? "T" : "L");
                        cs.setString(2, form.getLoginName().strip());
                        cs.setString(3, hash);
                        cs.setString(4, form.getIdNo());
                        cs.setString(5, form.getFullName());
                        cs.setString(6, form.getSex());
                        cs.setString(7, form.getPhone());
                        cs.registerOutParameter(8, Types.INTEGER);
                        cs.execute();
                        id = cs.getInt(8);
                    }
                } else {
                    id = insertAccount(form.getLoginName().strip(), hash);
                    try (PreparedStatement ps = session.connection().prepareStatement(
                            "insert into person (account_id, id_no, full_name, sex, phone) values (?, ?, ?, ?, ?)")) {
                        ps.setInt(1, id);
                        ps.setString(2, form.getRole() == Role.ADMIN ? null : form.getIdNo());
                        ps.setString(3, form.getFullName());
                        ps.setString(4, form.getSex());
                        ps.setString(5, form.getPhone());
                        ps.executeUpdate();
                    }
                    if (form.getRole() == Role.AGENT) {
                        insertAgent(id, form);
                    } else {
                        insertRow("insert into admin_user (account_id) values (?)", id);
                    }
                }
                form.setAccountId(id);
                if (avatar != null) {
                    updateAvatar(id, avatar);
                }
            } else {
                try (PreparedStatement ps = session.connection().prepareStatement(
                        "update account set login_name = ?" + (hash == null ? "" : ", password_hash = ?")
                                + " where account_id = ?")) {
                    ps.setString(1, form.getLoginName().strip());
                    if (hash == null) {
                        ps.setInt(2, accountId);
                    } else {
                        ps.setString(2, hash);
                        ps.setInt(3, accountId);
                    }
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = session.connection().prepareStatement(
                        "update person set id_no = ?, full_name = ?, sex = ?, phone = ? where account_id = ?")) {
                    ps.setString(1, form.getIdNo());
                    ps.setString(2, form.getFullName());
                    ps.setString(3, form.getSex());
                    ps.setString(4, form.getPhone());
                    ps.setInt(5, accountId);
                    ps.executeUpdate();
                }
                if (form.getRole() == Role.AGENT) {
                    try (PreparedStatement ps = session.connection().prepareStatement(
                            "update agent set staff_no = ?, company_no = ? where account_id = ?")) {
                        ps.setString(1, form.getStaffNo());
                        ps.setString(2, form.getCompanyNo());
                        ps.setInt(3, accountId);
                        ps.executeUpdate();
                    }
                }
                byte[] current = avatar(accountId);
                if (avatar == null) {
                    updateAvatar(accountId, null);
                } else if (!Arrays.equals(current, avatar)) {
                    updateAvatar(accountId, avatar);
                }
            }
            return null;
        });
    }
    private int insertAccount(String loginName, String hash) throws SQLException {
        try (PreparedStatement ps = session.connection().prepareStatement(
                "insert into account (login_name, password_hash) values (?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, loginName);
            ps.setString(2, hash);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }
    private void insertAgent(int accountId, Account form) throws SQLException {
        try (PreparedStatement ps = session.connection().prepareStatement(
                "insert into agent (account_id, staff_no, company_no) values (?, ?, ?)")) {
            ps.setInt(1, accountId);
            ps.setString(2, form.getStaffNo());
            ps.setString(3, form.getCompanyNo());
            ps.executeUpdate();
        }
    }
    private void insertRow(String sql, int accountId) throws SQLException {
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.executeUpdate();
        }
    }
    private void updateAvatar(int accountId, byte[] data) throws SQLException {
        if (data == null) {
            try (PreparedStatement ps = session.connection().prepareStatement(
                    "update person set avatar_image_id = null where account_id = ?")) {
                ps.setInt(1, accountId);
                ps.executeUpdate();
            }
            return;
        }
        int imageId;
        try (PreparedStatement ps = session.connection().prepareStatement(
                "insert into image (content, content_type) values (?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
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
    private byte[] avatar(int accountId) {
        String sql = "select i.content from person p join image i on i.image_id = p.avatar_image_id "
                + "where p.account_id = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBytes(1) : null;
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
