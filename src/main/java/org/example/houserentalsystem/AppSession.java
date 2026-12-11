package org.example.houserentalsystem;
import javafx.stage.Stage;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.Db;
import org.example.houserentalsystem.ui.Dialogs;
import java.sql.Connection;
public final class AppSession {
    private final Stage stage;
    private final Db database;
    private final Navigator navigator;
    private final PageCache pages = new PageCache();
    private Account account;
    private byte[] avatar;
    private boolean dirty;
    public AppSession(Stage stage) {
        this.stage = stage;
        this.database = new Db();
        this.navigator = new Navigator(this, stage);
    }
    public Stage stage() {
        return stage;
    }
    public Connection connection() {
        return database.connection();
    }
    public Navigator navigator() {
        return navigator;
    }
    public PageCache pages() {
        return pages;
    }
    public Account account() {
        return account;
    }
    public boolean isAdmin() {
        return account != null && account.getRole() == Role.ADMIN;
    }
    public Role role() {
        return account == null ? null : account.getRole();
    }
    public void signIn(Account user, byte[] userAvatar) {
        account = user;
        avatar = userAvatar;
        dirty = false;
    }
    public void signOut() {
        account = null;
        avatar = null;
        dirty = false;
        pages.clear();
    }
    public byte[] avatar() {
        return avatar;
    }
    public void markDirty() {
        dirty = true;
    }
    public void clearDirty() {
        dirty = false;
    }
    public boolean confirmDiscardChanges() {
        if (!dirty) {
            return true;
        }
        if (!Dialogs.confirm(stage, "有未保存的修改，确认放弃？")) {
            return false;
        }
        dirty = false;
        return true;
    }
    public void close() {
        database.close();
    }
}
