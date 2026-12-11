package org.example.houserentalsystem.model;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
    public long getAppId() { return appId; }
    public void setAppId(long appId) { this.appId = appId; }
    public String getUnitNo() { return unitNo; }
    public void setUnitNo(String unitNo) { this.unitNo = unitNo; }
    public int getTenantId() { return tenantId; }
    public void setTenantId(int tenantId) { this.tenantId = tenantId; }
    public LocalDate getStartOn() { return startOn; }
    public void setStartOn(LocalDate startOn) { this.startOn = startOn; }
    public LocalDate getEndOn() { return endOn; }
    public void setEndOn(LocalDate endOn) { this.endOn = endOn; }
    public BigDecimal getQuotedRent() { return quotedRent; }
    public void setQuotedRent(BigDecimal quotedRent) { this.quotedRent = quotedRent; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
    public Progress getProgress() { return progress; }
    public void setProgress(Progress progress) { this.progress = progress; }
    public Integer getReviewerId() { return reviewerId; }
    public void setReviewerId(Integer reviewerId) { this.reviewerId = reviewerId; }
    public LocalDateTime getReviewAt() { return reviewAt; }
    public void setReviewAt(LocalDateTime reviewAt) { this.reviewAt = reviewAt; }
    public BigDecimal getDealRent() { return dealRent; }
    public void setDealRent(BigDecimal dealRent) { this.dealRent = dealRent; }
    public Integer getRecordedBy() { return recordedBy; }
    public void setRecordedBy(Integer recordedBy) { this.recordedBy = recordedBy; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
    public boolean covers(LocalDate date) {
        return startOn != null && endOn != null
                && !date.isBefore(startOn) && date.isBefore(endOn);
    }
    public boolean isActiveLease(LocalDate today) { return progress == Progress.LEASED && covers(today); }
}
