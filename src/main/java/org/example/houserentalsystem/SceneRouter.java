package org.example.houserentalsystem;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.example.houserentalsystem.controller.MainController;
import org.example.houserentalsystem.model.Account;

import java.io.IOException;
import java.net.URL;

/** 页面路由：登录、注册、主界面。 */
public final class SceneRouter {

    private static final String VIEW_BASE = "/org/example/houserentalsystem/view/";
    private static Stage stage;

    private SceneRouter() {
    }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
        stage.setMinWidth(1024);
        stage.setMinHeight(700);
    }

    public static void showLogin() {
        Parent root = load(VIEW_BASE + "login.fxml");
        show(root, "房屋租赁管理系统 - 登录", 860, 620);
    }

    public static void showRegister() {
        Parent root = load(VIEW_BASE + "register.fxml");
        show(root, "房屋租赁管理系统 - 注册", 860, 760);
    }

    public static void showMain(Account account) {
        FXMLLoader loader = loader(VIEW_BASE + "main.fxml");
        Parent root = load(loader);
        MainController controller = loader.getController();
        controller.init(account);
        AppContext.setMain(controller);
        show(root, "房屋租赁管理系统 - " + account.getRole().getLabel() + " " + account.displayName(), 1360, 840);
    }

    private static Parent load(String resource) {
        return load(loader(resource));
    }

    private static FXMLLoader loader(String resource) {
        URL url = SceneRouter.class.getResource(resource);
        if (url == null) {
            throw new IllegalStateException("找不到界面文件：" + resource);
        }
        return new FXMLLoader(url);
    }

    private static Parent load(FXMLLoader loader) {
        try {
            return loader.load();
        } catch (IOException ex) {
            throw new IllegalStateException("界面加载失败：" + loader.getLocation(), ex);
        }
    }

    private static void show(Parent root, String title, double width, double height) {
        Scene scene = new Scene(root, width, height);
        URL css = SceneRouter.class.getResource("/org/example/houserentalsystem/view/app.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        stage.setTitle(title);
        stage.setScene(scene);
        stage.show();
    }
}