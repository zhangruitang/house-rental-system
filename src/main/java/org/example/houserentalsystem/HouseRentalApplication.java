package org.example.houserentalsystem;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
public final class HouseRentalApplication extends Application {
    private AppSession session;
    @Override
    public void start(Stage stage) {
        try {
            session = new AppSession(stage);
            stage.setTitle("房屋租赁系统");
            WindowPolicy.lock(stage);
            stage.setOnCloseRequest(event -> {
                if (!session.confirmDiscardChanges()) {
                    event.consume();
                }
            });
            PageRoutes.home(session);
            stage.show();
        } catch (Exception failure) {
            failure.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, "启动失败：" + failure.getMessage());
            WindowPolicy.lock(alert);
            alert.showAndWait();
            Platform.exit();
        }
    }
    @Override
    public void stop() {
        if (session != null) {
            session.close();
        }
    }
}
