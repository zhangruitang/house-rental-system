package org.example.houserentalsystem.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 租赁申请及其审核、成交结果。
 * 数据库里 review / lease 各以 app_id 为主键，这里合并成一个只读视图对象；
 * 审核结果用 Progress 表示，拒绝不再保存理由。
 */
public class Application {

    private long appId;
    private String unitNo;
    private int tenantId;
    private LocalDate startOn;
    private LocalDate endOn;
    private BigDecimal quotedRent;
    private LocalDateTime appliedAt;

    private Progress progress = Progress.PENDING;

    private Integer reviewerId;
    private LocalDateTime reviewAt;

    private BigDecimal dealRent;
    private Integer recordedBy;
    private LocalDateTime recordedAt;

    public long getAppId() {
        return appId;
    }

    public void setAppId(long appId) {
        this.appId = appId;
    }

    public String getUnitNo() {
        return unitNo;
    }

    public void setUnitNo(String unitNo) {
        this.unitNo = unitNo;
    }

    public int getTenantId() {
        return tenantId;
    }

    public void setTenantId(int tenantId) {
        this.tenantId = tenantId;
    }

    public LocalDate getStartOn() {
        return startOn;
    }

    public void setStartOn(LocalDate startOn) {
        this.startOn = startOn;
    }

    public LocalDate getEndOn() {
        return endOn;
    }

    public void setEndOn(LocalDate endOn) {
        this.endOn = endOn;
    }

    public BigDecimal getQuotedRent() {
        return quotedRent;
    }

    public void setQuotedRent(BigDecimal quotedRent) {
        this.quotedRent = quotedRent;
    }

    public LocalDateTime getAppliedAt() {
        return appliedAt;
    }

    public void setAppliedAt(LocalDateTime appliedAt) {
        this.appliedAt = appliedAt;
    }

    public Progress getProgress() {
        return progress;
    }

    public void setProgress(Progress progress) {
        this.progress = progress;
    }

    public Integer getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Integer reviewerId) {
        this.reviewerId = reviewerId;
    }

    public LocalDateTime getReviewAt() {
        return reviewAt;
    }

    public void setReviewAt(LocalDateTime reviewAt) {
        this.reviewAt = reviewAt;
    }

    public BigDecimal getDealRent() {
        return dealRent;
    }

    public void setDealRent(BigDecimal dealRent) {
        this.dealRent = dealRent;
    }

    public Integer getRecordedBy() {
        return recordedBy;
    }

    public void setRecordedBy(Integer recordedBy) {
        this.recordedBy = recordedBy;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }

    /** 租期是否覆盖指定业务日期：含起租日，不含退租日。 */
    public boolean covers(LocalDate date) {
        return startOn != null && endOn != null
                && !date.isBefore(startOn) && date.isBefore(endOn);
    }

    /** 是否处于有效租约（已成交且未到期）。 */
    public boolean isActiveLease(LocalDate today) {
        return progress == Progress.LEASED && covers(today);
    }

    public Application copy() {
        Application copy = new Application();
        copy.appId = appId;
        copy.unitNo = unitNo;
        copy.tenantId = tenantId;
        copy.startOn = startOn;
        copy.endOn = endOn;
        copy.quotedRent = quotedRent;
        copy.appliedAt = appliedAt;
        copy.progress = progress;
        copy.reviewerId = reviewerId;
        copy.reviewAt = reviewAt;
        copy.dealRent = dealRent;
        copy.recordedBy = recordedBy;
        copy.recordedAt = recordedAt;
        return copy;
    }
}