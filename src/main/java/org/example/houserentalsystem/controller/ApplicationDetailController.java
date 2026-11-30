package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.util.TimeUtil;
import org.example.houserentalsystem.util.Ui;

import java.math.BigDecimal;

/** 申请详情：租客/房东/中介/管理员共用，按角色显示审核或成交操作。 */
public class ApplicationDetailController {

    @FXML
    private Label titleLabel;
    @FXML
    private Label appIdValue;
    @FXML
    private Label progressValue;
    @FXML
    private Label propertyValue;
    @FXML
    private Label tenantValue;
    @FXML
    private Label tenantPhoneValue;
    @FXML
    private Label startValue;
    @FXML
    private Label endValue;
    @FXML
    private Label quoteValue;
    @FXML
    private Label appliedValue;
    @FXML
    private Label reviewValue;
    @FXML
    private Label reviewAtValue;
    @FXML
    private Label dealValue;
    @FXML
    private Label recordedAtValue;
    @FXML
    private Label agentValue;
    @FXML
    private Label ownerValue;
    @FXML
    private Label locationValue;
    @FXML
    private Label layoutValue;
    @FXML
    private Label areaValue;
    @FXML
    private HBox reviewActions;
    @FXML
    private HBox dealActions;
    @FXML
    private TextField dealRentField;

    private MainController main;
    private Tab tab;
    private Application application;

    public void init(MainController main, long appId, Tab tab) {
        this.main = main;
        this.tab = tab;
        this.application = AppContext.store().application(appId);
        if (application == null || !canSee(application)) {
            Ui.warn(main.window(), "无权查看该申请");
            main.closeTab(tab);
            return;
        }
        dealRentField.setText(application.getQuotedRent() == null ? ""
                : application.getQuotedRent().toPlainString());
        refresh();
    }

    private boolean canSee(Application candidate) {
        Account user = AppContext.user();
        Property property = AppContext.store().property(candidate.getUnitNo());
        if (property == null) {
            return false;
        }
        return switch (user.getRole()) {
            case ADMIN -> true;
            case TENANT -> candidate.getTenantId() == user.getAccountId();
            case LANDLORD -> property.getOwnerId() == user.getAccountId();
            case AGENT -> property.getAgentId() == user.getAccountId()
                    || Integer.valueOf(user.getAccountId()).equals(candidate.getRecordedBy());
        };
    }

    public void refresh() {
        if (application == null) {
            return;
        }
        application = AppContext.store().application(application.getAppId());
        Property property = AppContext.store().property(application.getUnitNo());
        Account tenant = AppContext.store().accountById(application.getTenantId());
        Account owner = property == null ? null : AppContext.store().accountById(property.getOwnerId());
        Account agent = property == null ? null : AppContext.store().accountById(property.getAgentId());
        Company company = agent == null ? null : AppContext.store().company(agent.getCompanyNo());

        titleLabel.setText("申请详情 · 申请号 " + application.getAppId());
        appIdValue.setText(String.valueOf(application.getAppId()));
        progressValue.setText(application.getProgress().getLabel());
        propertyValue.setText(property == null ? application.getUnitNo()
                : property.getUnitNo() + " " + property.getLocation());
        tenantValue.setText(tenant == null ? "—" : tenant.displayName() + "（" + tenant.getLoginName() + "）");
        tenantPhoneValue.setText(tenant == null ? "—" : tenant.getPhone());
        startValue.setText(TimeUtil.date(application.getStartOn()));
        endValue.setText(TimeUtil.date(application.getEndOn()));
        quoteValue.setText(TimeUtil.moneyPerMonth(application.getQuotedRent()));
        appliedValue.setText(TimeUtil.dateTime(application.getAppliedAt()));
        reviewValue.setText(application.getProgress() == Progress.PENDING ? "待审核"
                : application.getProgress() == Progress.REJECTED ? "未通过" : "已通过");
        reviewAtValue.setText(TimeUtil.dateTime(application.getReviewAt()));
        dealValue.setText(TimeUtil.moneyPerMonth(application.getDealRent()));
        recordedAtValue.setText(TimeUtil.dateTime(application.getRecordedAt()));
        agentValue.setText(agent == null ? "—"
                : agent.displayName() + "（" + agent.getStaffNo() + "）"
                + (company == null ? "" : " / " + company.getCompanyName()));
        ownerValue.setText(owner == null ? "—" : owner.displayName() + " / " + owner.getPhone());
        locationValue.setText(property == null ? "—" : property.getLocation());
        layoutValue.setText(property == null ? "—" : property.getLayoutName());
        areaValue.setText(property == null ? "—" : TimeUtil.area(property.getAreaM2()));

        Account user = AppContext.user();
        boolean landlordCanReview = user.getRole() == Role.LANDLORD
                && property != null && property.getOwnerId() == user.getAccountId()
                && application.getProgress() == Progress.PENDING;
        boolean agentCanDeal = user.getRole() == Role.AGENT
                && property != null && property.getAgentId() == user.getAccountId()
                && application.getProgress() == Progress.APPROVED;
        reviewActions.setVisible(landlordCanReview);
        reviewActions.setManaged(landlordCanReview);
        dealActions.setVisible(agentCanDeal);
        dealActions.setManaged(agentCanDeal);
    }

    @FXML
    private void onApprove() {
        if (!Ui.confirm(main.window(), "确认同意该申请？审核操作不能撤销。")) {
            return;
        }
        try {
            AppContext.store().reviewApplication(AppContext.user().getAccountId(),
                    application.getAppId(), true);
            afterAction("审核通过");
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    @FXML
    private void onReject() {
        if (!Ui.confirm(main.window(), "确认拒绝该申请？审核操作不能撤销。")) {
            return;
        }
        try {
            AppContext.store().reviewApplication(AppContext.user().getAccountId(),
                    application.getAppId(), false);
            afterAction("已拒绝申请");
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    @FXML
    private void onDeal() {
        BigDecimal rent;
        try {
            rent = new BigDecimal(dealRentField.getText().trim());
        } catch (RuntimeException ex) {
            Ui.warn(main.window(), "请输入有效的成交月租");
            return;
        }
        if (!Ui.confirm(main.window(), "确认按 " + TimeUtil.moneyPerMonth(rent) + " 登记成交？")) {
            return;
        }
        try {
            AppContext.store().recordLease(AppContext.user().getAccountId(),
                    application.getAppId(), rent);
            afterAction("成交登记完成");
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    private void afterAction(String message) {
        Ui.info(main.window(), message);
        main.status(message + "：申请号 " + application.getAppId());
        refresh();
    }

    @FXML
    private void onBack() {
        main.closeTab(tab);
    }
}