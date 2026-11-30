package org.example.houserentalsystem.controller;

import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;
import javafx.util.StringConverter;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.util.Ui;
import org.example.houserentalsystem.util.Validators;

import java.util.List;

/** 管理员新增/编辑人员与公司的对话框（代码构建，避免为每个表单再开 FXML）。 */
public final class Dialogs {

    private Dialogs() {
    }

    public record PersonForm(Account account, String password) {
    }

    public static PersonForm person(Window owner, Role role, Account existing, List<Company> companies) {
        boolean create = existing == null;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle((create ? "新增" : "编辑") + role.getLabel());
        dialog.initOwner(owner);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField login = new TextField(create ? "" : existing.getLoginName());
        PasswordField password = new PasswordField();
        PasswordField confirm = new PasswordField();
        password.setPromptText(create ? "至少 8 位" : "留空表示不修改");
        TextField name = new TextField(create ? "" : existing.getFullName());
        TextField idNo = new TextField(create ? "" : existing.getIdNo());
        ComboBox<String> sex = new ComboBox<>();
        sex.getItems().setAll("男", "女");
        sex.getSelectionModel().select(create ? "男" : existing.getSex());
        TextField phone = new TextField(create ? "" : existing.getPhone());
        TextField staff = new TextField(create ? "" : existing.getStaffNo());
        ComboBox<Company> company = new ComboBox<>();
        company.getItems().setAll(companies);
        company.setConverter(new StringConverter<>() {
            @Override
            public String toString(Company value) {
                return value == null ? "" : value.getCompanyName() + "（" + value.getCompanyNo() + "）";
            }

            @Override
            public Company fromString(String string) {
                return null;
            }
        });
        if (!create && existing.getCompanyNo() != null) {
            companies.stream().filter(c -> c.getCompanyNo().equals(existing.getCompanyNo())).findFirst()
                    .ifPresent(c -> company.getSelectionModel().select(c));
        }
        if (create && !companies.isEmpty()) {
            company.getSelectionModel().selectFirst();
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        int row = 0;
        grid.add(new Label("登录名"), 0, row);
        grid.add(login, 1, row++);
        grid.add(new Label("密码"), 0, row);
        grid.add(password, 1, row++);
        grid.add(new Label("确认密码"), 0, row);
        grid.add(confirm, 1, row++);
        grid.add(new Label("姓名"), 0, row);
        grid.add(name, 1, row++);
        grid.add(new Label("身份证号"), 0, row);
        grid.add(idNo, 1, row++);
        grid.add(new Label("性别"), 0, row);
        grid.add(sex, 1, row++);
        grid.add(new Label("联系电话"), 0, row);
        grid.add(phone, 1, row++);
        if (role == Role.AGENT) {
            grid.add(new Label("人员编号"), 0, row);
            grid.add(staff, 1, row++);
            grid.add(new Label("所属公司"), 0, row);
            grid.add(company, 1, row++);
        }
        dialog.getDialogPane().setContent(grid);

        while (true) {
            if (dialog.showAndWait().isEmpty() || dialog.getResult() != ButtonType.OK) {
                return null;
            }
            String error = Validators.firstError(
                    Validators.loginName(login.getText()),
                    create || (password.getText() != null && !password.getText().isEmpty())
                            ? Validators.password(password.getText()) : null,
                    password.getText() == null || password.getText().equals(confirm.getText())
                            ? null : "两次输入的密码不一致",
                    Validators.text(name.getText(), "姓名", 80),
                    Validators.identity(idNo.getText()),
                    Validators.sex(sex.getValue()),
                    Validators.phone(phone.getText()));
            if (error == null && role == Role.AGENT) {
                error = Validators.firstError(
                        Validators.staffNo(staff.getText()),
                        company.getValue() == null ? "请选择所属租赁公司" : null);
            }
            if (error != null) {
                Ui.warn(owner, error);
                continue;
            }
            Account account = new Account();
            account.setAccountId(create ? 0 : existing.getAccountId());
            account.setLoginName(login.getText().trim());
            account.setFullName(name.getText().trim());
            account.setIdNo(idNo.getText().trim());
            account.setSex(sex.getValue());
            account.setPhone(phone.getText().trim());
            account.setRole(role);
            if (role == Role.AGENT) {
                account.setStaffNo(staff.getText().trim());
                account.setCompanyNo(company.getValue().getCompanyNo());
            }
            return new PersonForm(account, password.getText());
        }
    }

    public static Company company(Window owner, Company existing) {
        boolean create = existing == null;
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(create ? "新增租赁公司" : "编辑租赁公司");
        dialog.initOwner(owner);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField no = new TextField(create ? "" : existing.getCompanyNo());
        no.setDisable(!create);
        TextField name = new TextField(create ? "" : existing.getCompanyName());
        TextField legal = new TextField(create ? "" : existing.getLegalName());
        TextField phone = new TextField(create ? "" : existing.getPhone());
        TextArea intro = new TextArea(create ? "" : existing.getIntro());
        intro.setPrefRowCount(4);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        int row = 0;
        grid.add(new Label("公司编号"), 0, row);
        grid.add(no, 1, row++);
        grid.add(new Label("公司名称"), 0, row);
        grid.add(name, 1, row++);
        grid.add(new Label("法人姓名"), 0, row);
        grid.add(legal, 1, row++);
        grid.add(new Label("联系电话"), 0, row);
        grid.add(phone, 1, row++);
        grid.add(new Label("公司介绍"), 0, row);
        grid.add(intro, 1, row);
        dialog.getDialogPane().setContent(grid);

        while (true) {
            if (dialog.showAndWait().isEmpty() || dialog.getResult() != ButtonType.OK) {
                return null;
            }
            String error = Validators.firstError(
                    Validators.companyNo(no.getText()),
                    Validators.text(name.getText(), "公司名称", 120),
                    Validators.text(legal.getText(), "法人姓名", 80),
                    Validators.phone(phone.getText()),
                    intro.getText() != null && intro.getText().length() > 1000
                            ? "公司介绍最多 1000 字" : null);
            if (error != null) {
                Ui.warn(owner, error);
                continue;
            }
            Company company = new Company();
            company.setCompanyNo(no.getText().trim());
            company.setCompanyName(name.getText().trim());
            company.setLegalName(legal.getText().trim());
            company.setPhone(phone.getText().trim());
            company.setIntro(intro.getText() == null ? "" : intro.getText().trim());
            return company;
        }
    }
}