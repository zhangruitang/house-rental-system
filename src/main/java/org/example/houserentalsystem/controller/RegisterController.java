package org.example.houserentalsystem.controller;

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
import org.example.houserentalsystem.util.Ui;
import org.example.houserentalsystem.util.Validators;

public class RegisterController {

    @FXML
    private ComboBox<Role> roleBox;

    @FXML
    private TextField loginField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private PasswordField confirmField;

    @FXML
    private TextField nameField;

    @FXML
    private TextField idNoField;

    @FXML
    private ComboBox<String> sexBox;

    @FXML
    private TextField phoneField;

    @FXML
    private Label messageLabel;

    @FXML
    public void initialize() {
        roleBox.getItems().setAll(Role.TENANT, Role.LANDLORD);
        roleBox.getSelectionModel().select(Role.TENANT);
        sexBox.getItems().setAll("男", "女");
        sexBox.getSelectionModel().select("男");
    }

    @FXML
    private void onSubmit() {
        String password = passwordField.getText();
        String confirm = confirmField.getText();
        String error = Validators.firstError(
                roleBox.getValue() == null ? "请选择注册角色" : null,
                Validators.loginName(loginField.getText()),
                Validators.password(password),
                password != null && password.equals(confirm) ? null : "两次输入的密码不一致",
                Validators.text(nameField.getText(), "姓名", 80),
                Validators.identity(idNoField.getText()),
                Validators.sex(sexBox.getValue()),
                Validators.phone(phoneField.getText()));
        if (error != null) {
            messageLabel.setText(error);
            return;
        }
        Account form = new Account();
        form.setLoginName(loginField.getText().trim());
        form.setFullName(nameField.getText().trim());
        form.setIdNo(idNoField.getText().trim());
        form.setSex(sexBox.getValue());
        form.setPhone(phoneField.getText().trim());
        try {
            AppContext.store().register(roleBox.getValue(), form, password);
            Ui.info(messageLabel.getScene().getWindow(), "注册成功，请使用新账户登录");
            SceneRouter.showLogin();
        } catch (BusinessException ex) {
            messageLabel.setText(ex.getMessage());
        }
    }

    @FXML
    private void onBack() {
        SceneRouter.showLogin();
    }
}