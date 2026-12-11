package org.example.houserentalsystem;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;
import java.util.ArrayList;
import java.util.List;
public final class Navigator {
    public static final int MAX_STEPS = 4;
    public record Route(String title, Runnable open) {
    }
    private final AppSession session;
    private final Stage stage;
    private final List<Route> history = new ArrayList<>();
    private WorkspaceShell shell;
    Navigator(AppSession session, Stage stage) {
        this.session = session;
        this.stage = stage;
    }
    public void bind(WorkspaceShell workspaceShell) {
        shell = workspaceShell;
        shell.paintTabs();
    }
    public void clearShell() {
        shell = null;
    }
    public void display(Parent root) {
        if (stage == null) {
            return;
        }
        if (stage.getScene() == null) {
            Scene scene = new Scene(root, 1040, 700);
            scene.getAccelerators().put(
                    new KeyCodeCombination(KeyCode.LEFT, KeyCombination.ALT_DOWN), this::back);
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(root);
        }
    }
    public void openRoot(String title, Runnable open) {
        history.clear();
        history.add(new Route(title, open));
        paint();
        open.run();
    }
    public void openChild(String title, Runnable open) {
        if (history.size() >= MAX_STEPS) {
            history.remove(MAX_STEPS - 1);
        }
        history.add(new Route(title, open));
        paint();
        open.run();
    }
    public void back() {
        if (history.size() <= 1 || !session.confirmDiscardChanges()) {
            return;
        }
        history.remove(history.size() - 1);
        paint();
        history.get(history.size() - 1).open().run();
    }
    public void backOr(Runnable fallback) {
        if (!session.confirmDiscardChanges()) {
            return;
        }
        if (history.size() > 1) {
            history.remove(history.size() - 1);
            paint();
            history.get(history.size() - 1).open().run();
        } else {
            fallback.run();
        }
    }
    public void openTab(int index) {
        if (index < 0 || index >= history.size() - 1 || !session.confirmDiscardChanges()) {
            return;
        }
        while (history.size() > index + 1) {
            history.remove(history.size() - 1);
        }
        paint();
        history.get(index).open().run();
    }
    public void reset() {
        history.clear();
        paint();
    }
    public List<Route> history() {
        return history;
    }
    public void paint() {
        if (shell != null) {
            shell.paintTabs();
        }
    }
}
