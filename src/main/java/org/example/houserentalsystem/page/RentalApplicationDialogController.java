package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.PageRoutes;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.repo.Tx;
import org.example.houserentalsystem.ui.DetailGrid;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.FormFeedback;
import org.example.houserentalsystem.ui.PictureView;
import org.example.houserentalsystem.util.Validators;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
public final class RentalApplicationDialogController implements PageLoader.SessionAware {
    private AppSession session;
    private Property property;
    private LocalDate originalStart;
    private LocalDate originalEnd;
    private Stage dialog;
    private boolean submitted;
    @FXML
    private javafx.scene.Parent pageRoot;
    @FXML
    private GridPane propertyInfoGrid;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private Label messageLabel;
    @FXML
    private Button resetButton;
    @FXML
    private Button submitButton;
    @FXML
    private Button cancelButton;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session, Property property) {
        List<Application> active = activeRentals(session, session.account().getAccountId());
        if (active.size() > 1 || !active.isEmpty() && active.getFirst().getProgress() != Progress.PENDING) {
            Dialogs.error(session.stage(), "请先处理当前租房流程，不能同时申请另一套房");
            return;
        }
        if (!active.isEmpty() && !Dialogs.confirm(session.stage(),
                "已有待审核申请，新申请保存成功后将撤回并替换原申请。是否继续？")) {
            return;
        }
        LocalDate initialStart = null;
        LocalDate initialEnd = null;
        if (!active.isEmpty() && active.getFirst().getUnitNo().equals(property.getUnitNo())) {
            initialStart = active.getFirst().getStartOn();
            initialEnd = active.getFirst().getEndOn();
        }
        final LocalDate firstStart = initialStart;
        final LocalDate firstEnd = initialEnd;
        PageLoader.Loaded<RentalApplicationDialogController> loaded =
                PageLoader.load("tenant-rental-application-dialog.fxml", session, controller -> {
                    RentalApplicationDialogController page = (RentalApplicationDialogController) controller;
                    page.property = property;
                    page.originalStart = firstStart;
                    page.originalEnd = firstEnd;
                });
        Stage stage = Dialogs.dialog(session.stage(), "提交租赁申请", loaded.root(), 460, 580);
        RentalApplicationDialogController page = loaded.controller();
        page.dialog = stage;
        page.wireCloseRequest();
        var previousFocus = session.stage().getScene() == null ? null : session.stage().getScene().getFocusOwner();
        page.show(previousFocus);
    }
    @FXML
    private void initialize() {
        DetailGrid.fill(propertyInfoGrid, propertyText(property));
        startDatePicker.setValue(originalStart);
        endDatePicker.setValue(originalEnd);
        messageLabel.setText("");
        PictureView.visible(messageLabel, false);
    }
    private void wireCloseRequest() {
        dialog.setOnCloseRequest(event -> {
            event.consume();
            handleCancel();
        });
        dialog.setOnShown(event -> startDatePicker.requestFocus());
    }
    private void show(javafx.scene.Node previousFocus) {
        dialog.showAndWait();
        if (submitted) {
            PageRoutes.menu(session, "我的租房");
        } else if (previousFocus != null && previousFocus.getScene() != null) {
            previousFocus.requestFocus();
        }
    }
    @FXML
    private void handleCancel() {
        boolean changed = !Objects.equals(startDatePicker.getValue(), originalStart)
                || !Objects.equals(endDatePicker.getValue(), originalEnd);
        if (changed && !Dialogs.confirm(dialog, "有未提交的修改，确认放弃？")) {
            return;
        }
        dialog.hide();
    }
    @FXML
    private void handleReset() {
        startDatePicker.setValue(originalStart);
        endDatePicker.setValue(originalEnd);
        messageLabel.setText("");
        PictureView.visible(messageLabel, false);
    }
    @FXML
    private void handleSubmit() {
        submitButton.setDisable(true);
        try {
            submitApplication(session.account().getAccountId(), property.getUnitNo(),
                    startDatePicker.getValue(), endDatePicker.getValue());
            submitted = true;
            dialog.hide();
        } catch (Exception failure) {
            FormFeedback.show(messageLabel, failure, focusHints());
        } finally {
            submitButton.setDisable(false);
        }
    }
    private Map<String, javafx.scene.control.Control> focusHints() {
        Map<String, javafx.scene.control.Control> hints = new LinkedHashMap<>();
        hints.put("租期", startDatePicker);
        return hints;
    }
    private void submitApplication(int tenantId, String unitNo, LocalDate startOn, LocalDate endOn) {
        if (session.role() != Role.TENANT || session.account().getAccountId() != tenantId) {
            throw new BusinessException("不能替其他租客申请");
        }
        String error = Validators.dateRange(startOn, endOn);
        if (error != null) {
            throw new BusinessException(error);
        }
        Tx.run(session.connection(), () -> {
            try (CallableStatement cs = session.connection()
                    .prepareCall("{call usp_submit_application(?, ?, ?, ?, ?)}")) {
                cs.setInt(1, tenantId);
                cs.setString(2, unitNo);
                cs.setDate(3, java.sql.Date.valueOf(startOn));
                cs.setDate(4, java.sql.Date.valueOf(endOn));
                cs.registerOutParameter(5, Types.BIGINT);
                cs.execute();
                cs.getLong(5);
            }
            return null;
        });
    }
    static List<Application> activeRentals(AppSession session, int tenantId) {
        List<Application> applications = new ArrayList<>();
        String sql = "select * from v_application where (progress in (N'待审核', N'已通过待成交') "
                + "or (progress = N'已成交' and end_on > cast(getdate() as date))) and tenant_no = ? "
                + "order by applied_at desc, app_id desc";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setInt(1, tenantId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    applications.add(RowMappers.application(rs));
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return applications;
    }
    private static String propertyText(Property property) {
        return "房产编号：" + property.getUnitNo()
                + "\n完整位置：" + property.getLocation()
                + "\n房产性质：" + property.getKind()
                + "\n户型：" + property.getLayoutName()
                + "\n建筑面积：" + property.getAreaM2() + " ㎡"
                + "\n月租：" + property.getAskRent() + " 元 / 月"
                + "\n当前出租：" + (property.isOccupied() ? "在租" : "空置");
    }
}
