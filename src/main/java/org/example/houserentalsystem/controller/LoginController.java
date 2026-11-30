package org.example.houserentalsystem.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.SceneRouter;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Role;

public class LoginController {

    @FXML
    private TextField loginField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private ComboBox<Role> roleBox;

    @FXML
    private Label messageLabel;

    @FXML
    public void initialize() {
        roleBox.getItems().setAll(Role.values());
        roleBox.getSelectionModel().select(Role.TENANT);
        Platform.runLater(loginField::requestFocus);
    }

    @FXML
    private void onLogin() {
        String login = loginField.getText();
        String password = passwordField.getText();
        Role role = roleBox.getValue();
        if (login == null || login.isBlank() || password == null || password.isEmpty()) {
            messageLabel.setText("请填写登录名和密码");
            return;
        }
        if (role == null) {
            messageLabel.setText("请选择登录角色");
            return;
        }
        try {
            Account account = AppContext.store().authenticate(login.trim(), password);
            if (account.getRole() != role) {
                messageLabel.setText("所选角色与账户身份不一致");
                return;
            }
            AppContext.setUser(account);
            SceneRouter.showMain(account);
        } catch (BusinessException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    @FXML
    private void onRegister() {
        SceneRouter.showRegister();
    }
}