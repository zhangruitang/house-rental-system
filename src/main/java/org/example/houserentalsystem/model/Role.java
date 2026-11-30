package org.example.houserentalsystem.model;

/** 四类用户角色。 */
public enum Role {
    TENANT("租客"),
    LANDLORD("房东"),
    AGENT("中介"),
    ADMIN("管理员");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static Role ofLabel(String label) {
        for (Role role : values()) {
            if (role.label.equals(label)) {
                return role;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return label;
    }
}