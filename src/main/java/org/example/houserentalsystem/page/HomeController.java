package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.PageRoutes;
import org.example.houserentalsystem.model.Role;
public final class HomeController implements PageLoader.SessionAware {
    private AppSession session;
    @FXML
    private StackPane pageRoot;
    @FXML
    private Label messageLabel;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session) {
        var loaded = PageLoader.load("home.fxml", session);
        session.navigator().reset();
        session.navigator().clearShell();
        session.navigator().display(loaded.root());
    }
    @FXML
    private void handleLogin() {
        LoginController.open(session);
    }
    @FXML
    private void handleRegister() {
        RegistrationController.open(session, Role.TENANT, () -> PageRoutes.home(session));
    }
}
