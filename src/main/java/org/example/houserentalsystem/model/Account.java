package org.example.houserentalsystem.model;
public class Account {
    private int accountId;
    private String loginName;
    private Role role;
    private String idNo;
    private String fullName;
    private String sex;
    private String phone;
    private String staffNo;
    private String companyNo;
    public int getAccountId() { return accountId; }
    public void setAccountId(int accountId) { this.accountId = accountId; }
    public String getLoginName() { return loginName; }
    public void setLoginName(String loginName) { this.loginName = loginName; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getIdNo() { return idNo; }
    public void setIdNo(String idNo) { this.idNo = idNo; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getSex() { return sex; }
    public void setSex(String sex) { this.sex = sex; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getStaffNo() { return staffNo; }
    public void setStaffNo(String staffNo) { this.staffNo = staffNo; }
    public String getCompanyNo() { return companyNo; }
    public void setCompanyNo(String companyNo) { this.companyNo = companyNo; }
    public String displayName() { return fullName == null || fullName.isBlank() ? loginName : fullName; }
    @Override
    public String toString() { return displayName(); }
}
