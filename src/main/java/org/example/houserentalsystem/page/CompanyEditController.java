package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.DirtyForm;
import org.example.houserentalsystem.ui.FormFeedback;
import org.example.houserentalsystem.ui.PictureView;
import org.example.houserentalsystem.util.Validators;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
public final class CompanyEditController implements PageLoader.SessionAware {
    private AppSession session;
    private Company original;
    private Runnable back = () -> { };
    private boolean replace;
    private List<TextField> inputs = List.of();
    private List<String> beforeIntro = List.of();
    private String sourceIntro = "";
    @FXML
    private GridPane pageRoot;
    @FXML
    private TextField companyNoField;
    @FXML
    private TextField companyNameField;
    @FXML
    private TextField legalNameField;
    @FXML
    private TextField phoneField;
    @FXML
    private TextField introLine1Field;
    @FXML
    private TextField introLine2Field;
    @FXML
    private TextField introLine3Field;
    @FXML
    private TextField introLine4Field;
    @FXML
    private Button viewLegacyButton;
    @FXML
    private Button replaceIntroButton;
    @FXML
    private Label messageLabel;
    @FXML
    private Button saveButton;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session, Company original, Runnable back) {
        String title = original == null ? "新增公司" : "公司资料 · " + original.getCompanyNo();
        session.navigator().openChild(title, () -> {
            var loaded = PageLoader.load("admin-company-create-edit.fxml", session, controller -> {
                CompanyEditController page = (CompanyEditController) controller;
                page.original = original;
                page.back = back;
            });
            session.navigator().display(loaded.root());
        });
    }
    @FXML
    private void initialize() {
        new WorkspaceShell(session, pageRoot, "基础资料维护", this::handleExport).install();
        saveButton.setText("保存公司资料");
        Company company = original == null ? new Company() : original;
        sourceIntro = Objects.toString(company.getIntro(), "");
        companyNoField.setText(Objects.toString(company.getCompanyNo(), ""));
        companyNoField.setEditable(original == null);
        companyNameField.setText(Objects.toString(company.getCompanyName(), ""));
        legalNameField.setText(Objects.toString(company.getLegalName(), ""));
        phoneField.setText(Objects.toString(company.getPhone(), ""));
        List<String> segments = splitIntro(sourceIntro);
        boolean legacy = sourceIntro.length() > 120 || segments.size() > 4;
        replace = !legacy;
        inputs = List.of(introLine1Field, introLine2Field, introLine3Field, introLine4Field);
        for (int i = 0; i < inputs.size(); i++) {
            TextField field = inputs.get(i);
            field.setText(!legacy && i < segments.size() ? segments.get(i) : "");
            field.setEditable(!legacy);
        }
        beforeIntro = inputValues();
        for (TextField field : inputs) {
            field.setTextFormatter(new TextFormatter<String>(change -> {
                String next = change.getControlNewText();
                List<String> values = inputs.stream()
                        .map(input -> input == field ? next : input.getText()).toList();
                String joined = String.join("\n", values).stripTrailing();
                return next.length() <= 40 && joined.length() <= 120 ? change : null;
            }));
        }
        PictureView.visible(viewLegacyButton, legacy);
        PictureView.visible(replaceIntroButton, legacy);
        messageLabel.setText("");
        PictureView.visible(messageLabel, false);
        DirtyForm.watch(pageRoot, session);
    }
    private static List<String> splitIntro(String intro) {
        List<String> segments = new ArrayList<>();
        for (String line : Objects.toString(intro, "").split("\n", -1)) {
            if (line.isEmpty()) {
                segments.add("");
            } else {
                for (int start = 0; start < line.length(); start += 40) {
                    segments.add(line.substring(start, Math.min(start + 40, line.length())));
                }
            }
        }
        return segments;
    }
    private List<String> inputValues() {
        return inputs.stream().map(TextField::getText).toList();
    }
    @FXML
    private void handleViewLegacy() {
        LongTextDialogController.show(session.stage(), "历史公司说明", sourceIntro);
    }
    @FXML
    private void handleReplaceIntro() {
        replace = true;
        for (TextField field : inputs) {
            field.setEditable(true);
            field.clear();
        }
        session.markDirty();
    }
    @FXML
    private void handleSave() {
        saveButton.setDisable(true);
        try {
            List<String> values = inputValues();
            Company form = new Company();
            form.setCompanyNo(companyNoField.getText().strip());
            form.setCompanyName(companyNameField.getText().strip());
            form.setLegalName(legalNameField.getText().strip());
            form.setPhone(phoneField.getText().strip());
            form.setIntro(!replace || values.equals(beforeIntro)
                    ? sourceIntro : String.join("\n", values).stripTrailing());
            saveCompany(form, original == null);
            session.clearDirty();
            back.run();
        } catch (Exception failure) {
            FormFeedback.show(messageLabel, failure, focusHints());
        } finally {
            saveButton.setDisable(false);
        }
    }
    @FXML
    private void handleReset() {
        if (!session.confirmDiscardChanges()) {
            return;
        }
        var loaded = PageLoader.load("admin-company-create-edit.fxml", session, controller -> {
            CompanyEditController page = (CompanyEditController) controller;
            page.original = original;
            page.back = back;
        });
        session.navigator().display(loaded.root());
    }
    @FXML
    private void handleCancel() {
        if (session.confirmDiscardChanges()) {
            back.run();
        }
    }
    @FXML
    private void handleExport() {
        Dialogs.info(session.stage(), "当前页面没有可以导出的表格");
    }
    private Map<String, Control> focusHints() {
        Map<String, Control> hints = new LinkedHashMap<>();
        hints.put("公司编号", companyNoField);
        hints.put("公司名称", companyNameField);
        hints.put("姓名", legalNameField);
        hints.put("电话", phoneField);
        hints.put("介绍", introLine1Field);
        return hints;
    }
    private void saveCompany(Company company, boolean create) {
        if (!session.isAdmin()) {
            throw new BusinessException("当前角色无权执行此操作");
        }
        String error = Validators.firstError(
                Validators.companyNo(company.getCompanyNo()),
                Validators.text(company.getCompanyName(), "公司名称", 120),
                Validators.text(company.getLegalName(), "法人姓名", 80),
                Validators.phone(company.getPhone()));
        if (error == null && company.getIntro() != null && company.getIntro().length() > 1000) {
            error = "公司介绍最多 1000 个字";
        }
        if (error != null) {
            throw new BusinessException(error);
        }
        Tx.run(session.connection(), () -> {
            String sql = create
                    ? "insert into company (company_name, legal_name, phone, intro, company_no) values (?, ?, ?, ?, ?)"
                    : "update company set company_name=?, legal_name=?, phone=?, intro=? where company_no=?";
            try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
                ps.setString(1, company.getCompanyName());
                ps.setString(2, company.getLegalName());
                ps.setString(3, company.getPhone());
                ps.setString(4, company.getIntro());
                ps.setString(5, company.getCompanyNo());
                if (ps.executeUpdate() == 0) {
                    throw new BusinessException("公司不存在");
                }
            }
            return null;
        });
    }
}
