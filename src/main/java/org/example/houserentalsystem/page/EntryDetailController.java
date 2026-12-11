package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.DetailGrid;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.PictureView;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
public final class EntryDetailController implements PageLoader.SessionAware {
    private AppSession session;
    private Object item;
    private Runnable back = () -> { };
    @FXML
    private GridPane pageRoot;
    @FXML
    private StackPane photoFrame;
    @FXML
    private ImageView avatarView;
    @FXML
    private Label photoStatusLabel;
    @FXML
    private TitledPane entryInfoPanel;
    @FXML
    private GridPane entryInfoGrid;
    @FXML
    private VBox entryInfoGridCell8;
    @FXML
    private Label messageLabel;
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
    public static void open(AppSession session, Object item, Runnable back) {
        if (session.role() != Role.ADMIN) {
            throw new IllegalArgumentException("只有管理员可以查看资料");
        }
        String title = item instanceof Account account
                ? "人员详情 · " + account.displayName()
                : "公司详情 · " + ((Company) item).getCompanyName();
        session.navigator().openChild(title, () -> {
            var loaded = PageLoader.load("admin-person-company-details.fxml", session, controller -> {
                EntryDetailController page = (EntryDetailController) controller;
                page.item = item;
                page.back = back;
            });
            session.navigator().display(loaded.root());
        });
    }
    @FXML
    private void initialize() {
        new WorkspaceShell(session, pageRoot, "基础资料维护", this::handleExport).install();
        byte[] avatar = null;
        String text;
        if (item instanceof Account account) {
            text = accountText(account);
            avatar = avatar(account.getAccountId());
        } else if (item instanceof Company company) {
            text = companyText(company);
        } else {
            throw new IllegalArgumentException("不支持的资料类型");
        }
        DetailGrid.fill(entryInfoGrid, text);
        PictureView.show(avatarView, avatar, 512, 512);
        photoStatusLabel.setText(avatar == null ? "暂无头像" : "");
        PictureView.visible(photoStatusLabel, avatar == null);
        boolean showAvatar = avatar != null;
        PictureView.visible(photoFrame, showAvatar);
        GridPane.setColumnIndex(entryInfoPanel, showAvatar ? 1 : 0);
        GridPane.setColumnSpan(entryInfoPanel, showAvatar ? 1 : 2);
        if (item instanceof Account account && account.getRole() == Role.AGENT) {
            Node companyCell = entryInfoGridCell8;
            GridPane.setColumnIndex(companyCell, 0);
            GridPane.setRowIndex(companyCell, 5);
            GridPane.setColumnSpan(companyCell, 2);
        }
        entryInfoPanel.setText(item instanceof Account ? "账户与身份" : "公司资料");
        messageLabel.setText("");
        PictureView.visible(messageLabel, false);
    }
    private String accountText(Account account) {
        String text = "账户编号：" + account.getAccountId()
                + "\n登录名：" + account.getLoginName()
                + "\n角色：" + account.getRole()
                + "\n姓名：" + account.getFullName()
                + "\n身份证：" + account.getIdNo()
                + "\n性别：" + account.getSex()
                + "\n联系电话：" + account.getPhone();
        if (account.getRole() == Role.AGENT) {
            text += "\n中介人员编号：" + account.getStaffNo()
                    + "\n所属公司：" + companyName(account.getAccountId());
        }
        return text;
    }
    private static String companyText(Company company) {
        return "公司编号：" + company.getCompanyNo()
                + "\n公司名称：" + company.getCompanyName()
                + "\n法人姓名：" + company.getLegalName()
                + "\n联系电话：" + company.getPhone()
                + "\n公司说明：" + company.getIntro();
    }
    @FXML
    private void handleEdit() {
        if (item instanceof Account account) {
            PersonEditController.open(session, account, account.getRole(),
                    () -> session.navigator().back());
        } else if (item instanceof Company company) {
            CompanyEditController.open(session, company, () -> session.navigator().back());
        }
    }
    @FXML
    private void handleDelete() {
        try {
            if (!Dialogs.confirm(session.stage(), "确认删除此资料？")) {
                return;
            }
            if (item instanceof Account account) {
                deleteAccount(account.getAccountId());
            } else if (item instanceof Company company) {
                deleteCompany(company.getCompanyNo());
            }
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
    private String companyName(int accountId) {
        String sql = "select c.company_name from agent g join company c on c.company_no = g.company_no "
                + "where g.account_id = ?";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : "未记录";
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
    }
    private void deleteAccount(int accountId) {
        if (!session.isAdmin()) {
            throw new BusinessException("当前角色无权执行此操作");
        }
        Tx.run(session.connection(), () -> {
            for (String sql : List.of("delete from tenant where account_id = ?",
                    "delete from landlord where account_id = ?",
                    "delete from agent where account_id = ?",
                    "delete from admin_user where account_id = ?",
                    "delete from person where account_id = ?",
                    "delete from account where account_id = ?")) {
                try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
                    ps.setInt(1, accountId);
                    ps.executeUpdate();
                }
            }
            return null;
        });
    }
    private void deleteCompany(String companyNo) {
        if (!session.isAdmin()) {
            throw new BusinessException("当前角色无权执行此操作");
        }
        Tx.run(session.connection(), () -> {
            try (PreparedStatement ps = session.connection()
                    .prepareStatement("delete from company where company_no = ?")) {
                ps.setString(1, companyNo);
                ps.executeUpdate();
            }
            return null;
        });
    }
}
