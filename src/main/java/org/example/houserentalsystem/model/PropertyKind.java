package org.example.houserentalsystem.model;

/** 房产性质，取值与数据库 CHECK 约束一致。 */
public enum PropertyKind {
    RESIDENTIAL("住宅"),
    APARTMENT("公寓"),
    COMMERCIAL("商业用地");

    private final String label;

    PropertyKind(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static PropertyKind ofLabel(String label) {
        for (PropertyKind kind : values()) {
            if (kind.label.equals(label)) {
                return kind;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return label;
    }
}