package org.example.houserentalsystem.model;
public enum Progress {
    PENDING("待审核"),
    APPROVED("已通过待成交"),
    REJECTED("已拒绝"),
    LEASED("已成交");
    private final String label;
    Progress(String label) { this.label = label; }
    public String getLabel() { return label; }
    public static Progress ofLabel(String label) {
        for (Progress progress : values()) {
            if (progress.label.equals(label)) { return progress; }
        }
        return PENDING;
    }
    @Override
    public String toString() { return label; }
}
