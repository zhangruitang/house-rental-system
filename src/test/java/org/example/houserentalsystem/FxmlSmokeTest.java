package org.example.houserentalsystem;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import org.example.houserentalsystem.controller.MainController;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.MemoryStore;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URL;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 界面冒烟测试：在 JavaFX 线程中加载全部 FXML，验证 fx:id 与控制器注入。
 * 不显示窗口，只构造节点。
 */
class FxmlSmokeTest {

    private static final String VIEW_BASE = "/org/example/houserentalsystem/view/";
    private static boolean started;

    @BeforeAll
    static void startToolkit() throws Exception {
        if (started) {
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        Platform.startup(latch::countDown);
        assertTrue(latch.await(20, TimeUnit.SECONDS), "JavaFX 工具包启动超时");
        started = true;
    }

    @Test
    void loginAndRegisterLoad() throws Exception {
        runOnFx(() -> {
            assertNotNull(load("login.fxml").getController());
            assertNotNull(load("register.fxml").getController());
            return null;
        });
    }

    @Test
    void allRolePagesLoad() throws Exception {
        runOnFx(() -> {
            for (Role role : Role.values()) {
                Account account = AppContext.store().accounts(role).get(0);
                AppContext.setUser(account);
                FXMLLoader loader = loader("main.fxml");
                Parent root = loader.load();
                MainController main = loader.getController();
                assertNotNull(root);
                main.init(account);
                AppContext.setMain(main);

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
            }
            return null;
        });
    }

    @Test
    void storeRulesWork() throws Exception {
        MemoryStore store = new MemoryStore();
        Account tenant = store.accounts(Role.TENANT).get(0);
        assertNotNull(store.authenticate(tenant.getLoginName(), "12345678"));
        assertThrows(org.example.houserentalsystem.exception.BusinessException.class,
                () -> store.authenticate(tenant.getLoginName(), "wrong-pass"));
    }

    private FXMLLoader loader(String file) {
        URL url = FxmlSmokeTest.class.getResource(VIEW_BASE + file);
        assertNotNull(url, "缺少界面文件 " + file);
        return new FXMLLoader(url);
    }

    private FXMLLoader load(String file) throws Exception {
        FXMLLoader loader = loader(file);
        loader.load();
        return loader;
    }

    private <T> T runOnFx(Callable<T> task) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS), "JavaFX 任务超时");
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
        return result.get();
    }
}