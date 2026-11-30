package org.example.houserentalsystem;

import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import netscape.javascript.JSObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

final class PrototypeView implements AutoCloseable {
    private static final String RESOURCE = "/org/example/houserentalsystem/prototype/";
    private static final String STYLESHEET = "interface.css";
    private static final String SCRIPT = "<script>";
    private static final String DEFERRED_SCRIPT = "<script id=\"rental-prototype-script\" type=\"text/plain\">";
    private final WebView view = new WebView();
    private final WebEngine engine = view.getEngine();
    private final PrototypeFiles files;
    private final String location;
    private final String compatibilityScript;
    private final ButtonType ok = new ButtonType("确定", ButtonBar.ButtonData.OK_DONE);
    private final ButtonType cancel = new ButtonType("取消", ButtonBar.ButtonData.CANCEL_CLOSE);

    PrototypeView(Stage owner, Path dataDirectory) throws IOException {
        String source = readResource("prototype.html");
        int scriptAt = source.indexOf(SCRIPT);
        if (scriptAt < 0 || source.indexOf(SCRIPT, scriptAt + SCRIPT.length()) >= 0) {
            throw new IOException("原型应包含一个内嵌脚本");
        }
        // 安装存储适配后再执行原型脚本，使初始化过程也读写持久化的数据。
        String deferredPage = source.substring(0, scriptAt) + DEFERRED_SCRIPT
                + source.substring(scriptAt + SCRIPT.length());
        compatibilityScript = readResource("webview-compat.js");
        byte[] stylesheet = readResource(STYLESHEET).getBytes(StandardCharsets.UTF_8);
        Path page = dataDirectory.resolve("prototype.html");
        location = page.toUri().toASCIIString();
        files = new PrototypeFiles(dataDirectory);
        try {
            files.installAsset(dataDirectory.resolve(STYLESHEET), stylesheet);
            files.installAsset(page, deferredPage.getBytes(StandardCharsets.UTF_8));
        } catch (IOException error) {
            files.close();
            throw error;
        }
        engine.setUserDataDirectory(dataDirectory.resolve("webview").toFile());
        engine.setOnAlert(event -> showMessage(owner, Alert.AlertType.INFORMATION, event.getData(), ok));
        engine.setConfirmHandler(message -> showMessage(owner, Alert.AlertType.CONFIRMATION,
                message, ok, cancel));
        engine.getLoadWorker().stateProperty().addListener((observable, previous, current) -> {
            if (current == Worker.State.SUCCEEDED && engine.getLocation().split("#", 2)[0].equals(location)) {
                JSObject window = (JSObject) engine.executeScript("window");
                window.setMember("rentalFiles", files);
                try {
                    engine.executeScript(compatibilityScript);
                    if (!homeReady()) {
                        throw new IllegalStateException("原型脚本未完成初始化");
                    }
                } catch (RuntimeException error) {
                    System.err.println(error.getMessage());
                    Platform.runLater(() -> showMessage(owner, Alert.AlertType.ERROR,
                            "界面无法启动，请检查本地演示数据目录。\n" + error.getMessage(), ok));
                } finally {
                    window.removeMember("rentalFiles");
                }
            } else if (current == Worker.State.FAILED) {
                Platform.runLater(() -> showMessage(owner, Alert.AlertType.ERROR, "无法加载原型页面。", ok));
            }
        });
    }

    WebView node() {
        return view;
    }

    Worker<Void> loadWorker() {
        return engine.getLoadWorker();
    }

    void load() {
        engine.load(location);
    }

    boolean homeReady() {
        return Boolean.TRUE.equals(engine.executeScript(
                """
                document.querySelectorAll('.quick-login button').length === 4
                && window.rentalDesktopReady === true
                && getComputedStyle(document.documentElement).getPropertyValue('--canvas').trim() !== ''
                """));
    }

    private boolean showMessage(Stage owner, Alert.AlertType type, String message, ButtonType... buttons) {
        Alert dialog = new Alert(type, message, buttons);
        dialog.initOwner(owner);
        dialog.setTitle("房屋租赁系统");
        dialog.setHeaderText(null);
        return dialog.showAndWait().orElse(cancel) == ok;
    }

    @Override
    public void close() throws IOException {
        files.close();
    }

    private static String readResource(String name) throws IOException {
        try (InputStream resource = PrototypeView.class.getResourceAsStream(RESOURCE + name)) {
            if (resource == null) {
                throw new IOException("缺少界面资源 " + name);
            }
            return new String(resource.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
