package org.example.houserentalsystem;

import org.example.houserentalsystem.controller.MainController;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.repo.DataStore;
import org.example.houserentalsystem.repo.MemoryStore;

/**
 * 应用级上下文：保存当前登录账户与数据访问实现。
 * 数据库连通后，只需把 STORE 换成 JdbcStore。
 */
public final class AppContext {

    private static final DataStore STORE = new MemoryStore();
    private static Account currentUser;
    private static MainController mainController;

    private AppContext() {
    }

    public static DataStore store() {
        return STORE;
    }

    public static Account user() {
        return currentUser;
    }

    public static void setUser(Account account) {
        currentUser = account;
    }

    public static MainController main() {
        return mainController;
    }

    public static void setMain(MainController controller) {
        mainController = controller;
    }

    public static void logout() {
        currentUser = null;
        mainController = null;
    }
}