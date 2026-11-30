package org.example.houserentalsystem;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import org.example.houserentalsystem.controller.MainController;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Role;

import java.net.URL;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 无窗口冒烟检查：启动 JavaFX 工具包，加载全部 FXML 与各角色主界面。
 * 供构建脚本直接运行，不依赖测试框架。
 */
public final class SmokeChecker {

    private static final String VIEW_BASE = "/org/example/houserentalsystem/view/";

    private SmokeChecker() {
    }

    public static void main(String[] args) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.startup(() -> {
            try {
                check();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(60, TimeUnit.SECONDS)) {
            System.out.println("SMOKE TIMEOUT");
            System.exit(3);
        }
        if (error.get() != null) {
            error.get().printStackTrace();
            System.out.println("SMOKE FAILED");
            System.exit(2);
        }
        System.out.println("SMOKE OK");
        Platform.exit();
        System.exit(0);
    }

    private static void check() throws Exception {
        load("login.fxml");
        load("register.fxml");
        for (Role role : Role.values()) {
            Account account = AppContext.store().accounts(role).get(0);
            AppContext.setUser(account);
            FXMLLoader loader = loader("main.fxml");
            Parent root = loader.load();
            MainController main = loader.getController();
            if (root == null || main == null) {
                throw new IllegalStateException("主界面未正确加载：" + role);
            }
            main.init(account);
            AppContext.setMain(main);
            style(root);
            System.out.println("  loaded main for " + role.getLabel());

            String unitNo = AppContext.store().properties().stream()
                    .filter(p -> role != Role.LANDLORD || p.getOwnerId() == account.getAccountId())
                    .filter(p -> role != Role.AGENT || p.getAgentId() == account.getAccountId())
                    .findFirst().orElseThrow().getUnitNo();
            main.openPropertyDetail(unitNo);

            long appId = AppContext.store().applications().stream()
                    .filter(a -> role != Role.LANDLORD || AppContext.store()
                            .property(a.getUnitNo()).getOwnerId() == account.getAccountId())
                    .filter(a -> role != Role.TENANT || a.getTenantId() == account.getAccountId())
                    .findFirst().orElseThrow().getAppId();
            main.openApplicationDetail(appId);

            if (role == Role.ADMIN || role == Role.AGENT) {
                main.openPropertyEditor(unitNo);
            }
            if (role == Role.ADMIN) {
                main.openPropertyEditor(null);
            }
        }
    }

    /** 应用样式并执行一次布局，暴露 CSS 与布局阶段的异常。 */
    private static void style(Parent root) {
        Scene scene = new Scene(root);
        URL css = SmokeChecker.class.getResource("/org/example/houserentalsystem/view/app.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        root.applyCss();
        root.layout();
    }

    private static FXMLLoader loader(String file) {
        URL url = SmokeChecker.class.getResource(VIEW_BASE + file);
        if (url == null) {
            throw new IllegalStateException("缺少界面文件 " + file);
        }
        return new FXMLLoader(url);
    }

    private static void load(String file) throws Exception {
        FXMLLoader loader = loader(file);
        loader.load();
        if (loader.getController() == null) {
            throw new IllegalStateException("控制器未注入 " + file);
        }
    }
}