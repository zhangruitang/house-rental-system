package org.example.houserentalsystem;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import org.example.houserentalsystem.ui.UiStyle;
import java.io.IOException;
import java.net.URL;
import java.util.function.Consumer;
public final class PageLoader {
    public record Loaded<C>(Parent root, C controller) {
    }
    public interface SessionAware {
        void attachSession(AppSession session);
    }
    private PageLoader() {
    }
    public static <C> Loaded<C> load(String fxmlFile, AppSession session, Consumer<Object> prepare) {
        URL url = PageLoader.class.getResource("/org/example/houserentalsystem/view/" + fxmlFile);
        if (url == null) {
            throw new IllegalStateException("找不到页面文件 view/" + fxmlFile);
        }
        FXMLLoader loader = new FXMLLoader(url);
        loader.setControllerFactory(type -> {
            try {
                Object controller = type.getDeclaredConstructor().newInstance();
                if (controller instanceof SessionAware aware) {
                    aware.attachSession(session);
                }
                if (prepare != null) {
                    prepare.accept(controller);
                }
                return controller;
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("无法创建页面 Controller：" + type.getName(), error);
            }
        });
        try {
            Parent root = loader.load();
            UiStyle.apply(loader.getNamespace().values());
            return new Loaded<>(root, loader.getController());
        } catch (IOException error) {
            throw new IllegalStateException("无法加载页面 view/" + fxmlFile, error);
        }
    }
    public static <C> Loaded<C> load(String fxmlFile, AppSession session) {
        return load(fxmlFile, session, null);
    }
    public static <C> Loaded<C> load(String fxmlFile, Consumer<Object> prepare) {
        URL url = PageLoader.class.getResource("/org/example/houserentalsystem/view/" + fxmlFile);
        if (url == null) {
            throw new IllegalStateException("找不到页面文件 view/" + fxmlFile);
        }
        FXMLLoader loader = new FXMLLoader(url);
        loader.setControllerFactory(type -> {
            try {
                Object controller = type.getDeclaredConstructor().newInstance();
                if (prepare != null) {
                    prepare.accept(controller);
                }
                return controller;
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("无法创建窗口 Controller：" + type.getName(), error);
            }
        });
        try {
            Parent root = loader.load();
            UiStyle.apply(loader.getNamespace().values());
            return new Loaded<>(root, loader.getController());
        } catch (IOException error) {
            throw new IllegalStateException("无法加载页面 view/" + fxmlFile, error);
        }
    }
}
