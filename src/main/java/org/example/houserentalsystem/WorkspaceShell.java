package org.example.houserentalsystem;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.PictureView;
import java.util.List;
public final class WorkspaceShell {
    private static final String ABOUT_TEXT =
            "房屋租赁系统\nJavaFX 界面 + SQL Server 数据库\n四角色：租客、房东、中介、管理员";
    private final AppSession session;
    private final Parent pageRoot;
    private final Runnable exportAction;
    private final String activeMenu;
    private final Label identityLabel;
    private final ImageView avatarView;
    private final StackPane avatarFrame;
    private final Button backButton;
    private final ToggleButton[] navButtons;
    private final MenuItem exportItem;
    private final MenuItem backupItem;
    private final MenuItem logoutItem;
    private final MenuItem aboutItem;
    private final HBox[] tabSlots;
    private final Button[] normalTitles;
    private final Button[] activeTitles;
    private final Label[] tabSeparators;
    public WorkspaceShell(AppSession session, Parent pageRoot, String activeMenu, Runnable exportAction) {
        this.session = session;
        this.pageRoot = pageRoot;
        this.activeMenu = activeMenu;
        this.exportAction = exportAction;
        identityLabel = node("identity", Label.class);
        avatarView = node("avatar", ImageView.class);
        avatarFrame = node("identityAvatarFrame", StackPane.class);
        backButton = node("navBack", Button.class);
        navButtons = new ToggleButton[]{
                node("nav1", ToggleButton.class),
                node("nav2", ToggleButton.class),
                node("nav3", ToggleButton.class)
        };
        tabSlots = new HBox[]{
                node("tabSlot0", HBox.class),
                node("tabSlot1", HBox.class),
                node("tabSlot2", HBox.class),
                node("tabSlot3", HBox.class)
        };
        normalTitles = new Button[]{
                node("tabTitle0", Button.class),
                node("tabTitle1", Button.class),
                node("tabTitle2", Button.class),
                node("tabTitle3", Button.class)
        };
        activeTitles = new Button[]{
                node("tabTitleActive0", Button.class),
                node("tabTitleActive1", Button.class),
                node("tabTitleActive2", Button.class),
                node("tabTitleActive3", Button.class)
        };
        tabSeparators = new Label[]{
                null,
                node("tabSep1", Label.class),
                node("tabSep2", Label.class),
                node("tabSep3", Label.class)
        };
        MenuBar menuBar = node("menuBar", MenuBar.class);
        Menu fileMenu = menuBar.getMenus().get(0);
        exportItem = fileMenu.getItems().get(0);
        backupItem = fileMenu.getItems().get(1);
        logoutItem = fileMenu.getItems().get(3);
        aboutItem = menuBar.getMenus().get(2).getItems().get(0);
    }
    public void install() {
        identityLabel.setText(session.account().displayName() + " / " + session.account().getLoginName()
                + " · " + session.account().getRole());
        byte[] avatar = session.avatar();
        PictureView.show(avatarView, avatar, 24, 24);
        PictureView.visible(avatarFrame, avatar != null);
        String[] menus = menuNames(session.role());
        ToggleGroup group = new ToggleGroup();
        for (int i = 0; i < navButtons.length; i++) {
            ToggleButton button = navButtons[i];
            button.setToggleGroup(group);
            boolean used = i < menus.length;
            PictureView.visible(button, used);
            if (used) {
                String menu = menus[i];
                button.setText(menu);
                button.setOnAction(event -> chooseMenu(menu));
            }
        }
        selectActiveToggle();
        Menu business = ((MenuBar) node("menuBar", MenuBar.class)).getMenus().get(1);
        for (int i = 0; i < business.getItems().size(); i++) {
            MenuItem item = business.getItems().get(i);
            boolean used = i < menus.length;
            item.setVisible(used);
            item.setText(used ? menus[i] : "功能");
            if (used) {
                String menu = menus[i];
                item.setOnAction(event -> chooseMenu(menu));
            }
        }
        exportItem.setOnAction(event -> exportAction.run());
        backupItem.setOnAction(event -> backupDatabase());
        logoutItem.setOnAction(event -> PageRoutes.home(session));
        aboutItem.setOnAction(event -> Dialogs.info(session.stage(), ABOUT_TEXT));
        node("logout", Button.class).setOnAction(event -> PageRoutes.home(session));
        backButton.setOnAction(event -> session.navigator().back());
        session.navigator().bind(this);
    }
    private void chooseMenu(String menu) {
        if (session.confirmDiscardChanges()) {
            PageRoutes.menu(session, menu);
        } else {
            selectActiveToggle();
        }
    }
    private void selectActiveToggle() {
        for (ToggleButton button : navButtons) {
            button.setSelected(button.isVisible() && button.getText().equals(activeMenu));
        }
    }
    public void paintTabs() {
        List<Navigator.Route> history = session.navigator().history();
        for (int i = 0; i < Navigator.MAX_STEPS; i++) {
            boolean present = i < history.size();
            PictureView.visible(tabSlots[i], present);
            if (!present) {
                continue;
            }
            String title = history.get(i).title();
            boolean active = i == history.size() - 1;
            normalTitles[i].setText(title);
            activeTitles[i].setText(title);
            PictureView.visible(normalTitles[i], !active);
            PictureView.visible(activeTitles[i], active);
            normalTitles[i].setAccessibleText("返回 " + title);
            activeTitles[i].setAccessibleText(title + "，当前页");
            int index = i;
            normalTitles[i].setOnAction(event -> session.navigator().openTab(index));
            activeTitles[i].setOnAction(event -> {
            });
        }
        for (int i = 1; i < Navigator.MAX_STEPS; i++) {
            PictureView.visible(tabSeparators[i], i < history.size());
        }
        backButton.setDisable(history.size() <= 1);
    }
    private void backupDatabase() {
        try {
            String file = DatabaseBackup.run(session);
            Dialogs.info(session.stage(), "数据库已备份到：\n" + file);
        } catch (Exception failure) {
            Dialogs.error(session.stage(), failure.getMessage());
        }
    }
    private static String[] menuNames(Role role) {
        return switch (role) {
            case TENANT -> new String[]{"房源大厅", "我的租房"};
            case LANDLORD -> new String[]{"我的房产", "申请审核"};
            case AGENT -> new String[]{"受托房产", "成交登记", "录入房源"};
            case ADMIN -> new String[]{"房源管理", "基础资料维护"};
        };
    }
    private <T extends Node> T node(String id, Class<T> type) {
        Node node = pageRoot.lookup("#" + id);
        if (!type.isInstance(node)) {
            throw new IllegalStateException("页面顶栏缺少控件 " + id);
        }
        return type.cast(node);
    }
}
