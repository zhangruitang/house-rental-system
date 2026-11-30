package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.Window;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.SceneRouter;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.util.Ui;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 主界面：菜单、页签、当前用户与页面导航。 */
public class MainController {

    private static final String VIEW_BASE = "/org/example/houserentalsystem/view/";

    @FXML
    private BorderPane root;
    @FXML
    private MenuBar menuBar;
    @FXML
    private Label userLabel;
    @FXML
    private TabPane tabPane;
    @FXML
    private Label statusLabel;

    private Account account;
    private final Map<String, Tab> pageTabs = new LinkedHashMap<>();
    private final Map<String, Object> pageControllers = new HashMap<>();

    public void init(Account account) {
        this.account = account;
        userLabel.setText(account.displayName() + "（" + account.getRole().getLabel() + "） · 账户 "
                + account.getLoginName() + " / " + account.getAccountId());
        buildMenus();
        buildPages();
        status("登录成功，欢迎使用房屋租赁管理系统");
    }

    public Account account() {
        return account;
    }

    public Window window() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }

    public void status(String message) {
        statusLabel.setText(message);
    }

    // ==================== 菜单 ====================

    private void buildMenus() {
        Menu system = new Menu("系统");
        MenuItem logout = new MenuItem("退出登录");
        logout.setOnAction(event -> onLogout());
        MenuItem exit = new MenuItem("退出程序");
        exit.setOnAction(event -> javafx.application.Platform.exit());
        system.getItems().addAll(logout, new SeparatorMenuItem(), exit);

        Menu business = new Menu("业务");
        for (PageSpec spec : pageSpecs()) {
            MenuItem item = new MenuItem(spec.title());
            item.setOnAction(event -> showPage(spec.title()));
            business.getItems().add(item);
        }

        Menu help = new Menu("帮助");
        MenuItem guide = new MenuItem("操作说明");
        guide.setOnAction(event -> Ui.info(window(),
                "1. 通过“业务”菜单或页签切换功能。\n"
                        + "2. 表格双击行可查看详情。\n"
                        + "3. 管理员在“基础资料”中维护人员与公司。"));
        MenuItem about = new MenuItem("关于本系统");
        about.setOnAction(event -> Ui.info(window(),
                "房屋租赁管理系统\n数据库综合应用课程设计\n班级 2520702\n张瑞堂 2025213605"));
        help.getItems().addAll(guide, about);

        menuBar.getMenus().addAll(system, business, help);
    }

    private List<PageSpec> pageSpecs() {
        List<PageSpec> specs = new ArrayList<>();
        switch (account.getRole()) {
            case TENANT -> {
                specs.add(new PageSpec("房源大厅", "tenant-hall.fxml"));
                specs.add(new PageSpec("我的租房", "tenant-rental.fxml"));
            }
            case LANDLORD -> {
                specs.add(new PageSpec("我的房产", "landlord-properties.fxml"));
                specs.add(new PageSpec("申请列表", "landlord-applications.fxml"));
            }
            case AGENT -> {
                specs.add(new PageSpec("受托房产", "agent-properties.fxml"));
                specs.add(new PageSpec("成交登记", "agent-deals.fxml"));
                specs.add(new PageSpec("录入房源", "property-editor.fxml"));
            }
            case ADMIN -> {
                specs.add(new PageSpec("房源管理", "admin-properties.fxml"));
                specs.add(new PageSpec("基础资料管理", "admin-master.fxml"));
            }
        }
        return specs;
    }

    private void buildPages() {
        for (PageSpec spec : pageSpecs()) {
            createPage(spec);
        }
        if (!tabPane.getTabs().isEmpty()) {
            tabPane.getSelectionModel().selectFirst();
        }
    }

    private void createPage(PageSpec spec) {
        try {
            FXMLLoader loader = new FXMLLoader(resource(spec.fxml()));
            Parent content = loader.load();
            Object controller = loader.getController();
            if (controller instanceof PageController pageController) {
                pageController.init(this);
            }
            Tab tab = new Tab(spec.title(), content);
            tab.setClosable(false);
            pageTabs.put(spec.title(), tab);
            pageControllers.put(spec.title(), controller);
            tabPane.getTabs().add(tab);
        } catch (IOException ex) {
            throw new IllegalStateException("页面加载失败：" + spec.fxml(), ex);
        }
    }

    // ==================== 页面导航 ====================

    public void showPage(String title) {
        Tab tab = pageTabs.get(title);
        if (tab == null) {
            PageSpec spec = pageSpecs().stream().filter(s -> s.title().equals(title))
                    .findFirst().orElse(null);
            if (spec == null) {
                return;
            }
            createPage(spec);
            tab = pageTabs.get(title);
        }
        tabPane.getSelectionModel().select(tab);
        Object controller = pageControllers.get(title);
        if (controller instanceof Refreshable refreshable) {
            refreshable.refresh();
        }
    }

    public void openPropertyDetail(String unitNo) {
        openDetailTab("房源详情", "house-detail.fxml", loader ->
                ((HouseDetailController) loader.getController()).init(this, unitNo, lastTab));
    }

    public void openApplicationDetail(long appId) {
        openDetailTab("申请详情", "application-detail.fxml", loader ->
                ((ApplicationDetailController) loader.getController()).init(this, appId, lastTab));
    }

    public void openPropertyEditor(String unitNo) {
        openDetailTab(unitNo == null ? "录入房源" : "编辑房源", "property-editor.fxml", loader ->
                ((PropertyEditorController) loader.getController()).init(this, unitNo, lastTab));
    }

    private Tab lastTab;

    private void openDetailTab(String title, String fxml, java.util.function.Consumer<FXMLLoader> initializer) {
        try {
            FXMLLoader loader = new FXMLLoader(resource(fxml));
            Parent content = loader.load();
            Tab tab = new Tab(title, content);
            tab.setClosable(false);
            lastTab = tab;
            tabPane.getTabs().add(tab);
            tabPane.getSelectionModel().select(tab);
            // 先挂到页签上再初始化，控制器校验失败关闭页签时不会残留空页
            initializer.accept(loader);
        } catch (IOException ex) {
            throw new IllegalStateException("页面加载失败：" + fxml, ex);
        }
    }

    public void closeTab(Tab tab) {
        if (tab != null) {
            tabPane.getTabs().remove(tab);
        }
    }

    public void showLandlordApplicationsFor(String unitNo) {
        showPage("申请列表");
        Object controller = pageControllers.get("申请列表");
        if (controller instanceof LandlordApplicationController applications) {
            applications.filterByProperty(unitNo);
        }
    }

    @FXML
    private void onLogout() {
        if (Ui.confirm(window(), "确认退出登录？")) {
            AppContext.logout();
            SceneRouter.showLogin();
        }
    }

    private URL resource(String name) {
        URL url = MainController.class.getResource(VIEW_BASE + name);
        if (url == null) {
            throw new IllegalStateException("找不到界面文件：" + name);
        }
        return url;
    }

    private record PageSpec(String title, String fxml) {
    }
}