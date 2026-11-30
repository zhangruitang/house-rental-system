package org.example.houserentalsystem;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** 默认在 JavaFX 窗口中运行 HTML 原型。 */
public class HouseRentalApplication extends Application {
    private PrototypeView prototype;

    @Override
    public void start(Stage stage) throws Exception {
        boolean selfTest = getParameters().getRaw().contains("--self-test");
        if (getParameters().getRaw().contains("--native-ui")) {
            SceneRouter.init(stage);
            SceneRouter.showLogin();
            if (selfTest) {
                finishSelfTest();
            }
            return;
        }

        String dataOverride = getParameters().getNamed().get("data-dir");
        Path testDirectory = selfTest && dataOverride == null
                ? Files.createTempDirectory("house-rental-self-test-") : null;
        Path dataDirectory = dataOverride != null ? Path.of(dataOverride)
                : testDirectory != null ? testDirectory : defaultDataDirectory();
        prototype = new PrototypeView(stage, dataDirectory.toAbsolutePath().normalize());
        stage.setTitle("房屋租赁系统");
        stage.setScene(new Scene(prototype.node(), 1360, 840));
        stage.show();
        if (selfTest) {
            PauseTransition timeout = new PauseTransition(Duration.seconds(15));
            timeout.setOnFinished(event -> failSelfTest("等待原型加载超时"));
            timeout.play();
            prototype.loadWorker().stateProperty().addListener((observable, previous, current) -> {
                if (current == Worker.State.FAILED || current == Worker.State.CANCELLED) {
                    failSelfTest("原型加载失败: " + prototype.loadWorker().getException());
                } else if (current == Worker.State.SUCCEEDED) {
                    timeout.stop();
                    if (!prototype.homeReady()) {
                        failSelfTest("原型首页或兼容层未成功加载");
                    }
                    System.out.println("PROTOTYPE HOME OK");
                    finishSelfTest();
                }
            });
        }
        prototype.load();
    }

    @Override
    public void stop() throws IOException {
        if (prototype != null) {
            prototype.close();
        }
    }

    private static Path defaultDataDirectory() {
        String local = System.getenv("LOCALAPPDATA");
        return local == null || local.isBlank()
                ? Path.of(System.getProperty("user.home"), ".house-rental-system")
                : Path.of(local, "HouseRentalSystem");
    }

    private static void finishSelfTest() {
        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(event -> Platform.exit());
        pause.play();
    }

    private static void failSelfTest(String message) {
        System.err.println(message);
        System.exit(1);
    }
}
