package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.layout.GridPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.PageRoutes;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.ui.Dialogs;
public final class NoCurrentRentalController implements PageLoader.SessionAware {
    private AppSession session;
    @FXML
    private GridPane pageRoot;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session) {
        session.navigator().openRoot("我的租房", () -> {
            var loaded = PageLoader.load("tenant-no-current-rental.fxml", session);
            session.navigator().display(loaded.root());
        });
    }
    @FXML
    private void initialize() {
        new WorkspaceShell(session, pageRoot, "我的租房", this::handleExport).install();
    }
    @FXML
    private void handleBrowse() {
        PageRoutes.menu(session, "房源大厅");
    }
    @FXML
    private void handleExport() {
        Dialogs.info(session.stage(), "当前页面没有可以导出的表格");
    }
}
