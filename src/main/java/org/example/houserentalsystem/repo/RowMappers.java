package org.example.houserentalsystem.repo;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.PropertyKind;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Role;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
public final class RowMappers {
    private RowMappers() {
    }
    public static Account account(ResultSet rs) throws SQLException {
        Account account = new Account();
        account.setAccountId(rs.getInt("account_id"));
        account.setLoginName(rs.getString("login_name"));
        account.setRole(Role.ofLabel(rs.getString("role_name")));
        account.setIdNo(rs.getString("id_no"));
        account.setFullName(rs.getString("full_name"));
        account.setSex(rs.getString("sex"));
        account.setPhone(rs.getString("phone"));
        account.setStaffNo(rs.getString("staff_no"));
        account.setCompanyNo(rs.getString("company_no"));
        return account;
    }
    public static Company company(ResultSet rs) throws SQLException {
        Company company = new Company();
        company.setCompanyNo(rs.getString("company_no"));
        company.setCompanyName(rs.getString("company_name"));
        company.setLegalName(rs.getString("legal_name"));
        company.setPhone(rs.getString("phone"));
        company.setIntro(rs.getString("intro"));
        return company;
    }
    public static Property property(ResultSet rs) throws SQLException {
        Property property = new Property();
        property.setUnitNo(rs.getString("unit_no"));
        property.setOwnerId(rs.getInt("owner_id"));
        property.setAgentId(rs.getInt("agent_id"));
        property.setLayoutName(rs.getString("layout_name"));
        property.setAreaM2(rs.getBigDecimal("area_m2"));
        property.setKind(PropertyKind.ofLabel(rs.getString("kind")));
        property.setAskRent(rs.getBigDecimal("ask_rent"));
        property.setLocation(rs.getString("location"));
        property.setDescription(rs.getString("description"));
        property.setOccupied("在租".equals(rs.getString("occupied")));
        return property;
    }
    public static Application application(ResultSet rs) throws SQLException {
        Application application = new Application();
        application.setAppId(rs.getLong("app_id"));
        application.setUnitNo(rs.getString("unit_no"));
        application.setTenantId(rs.getInt("tenant_no"));
        application.setStartOn(rs.getDate("start_on").toLocalDate());
        application.setEndOn(rs.getDate("end_on").toLocalDate());
        application.setQuotedRent(rs.getBigDecimal("quoted_rent"));
        application.setAppliedAt(dateTime(rs.getTimestamp("applied_at")));
        application.setProgress(Progress.ofLabel(rs.getString("progress")));
        application.setReviewerId(integer(rs, "reviewer_id"));
        application.setReviewAt(dateTime(rs.getTimestamp("review_at")));
        application.setRecordedBy(integer(rs, "recorded_by"));
        application.setDealRent(rs.getBigDecimal("deal_rent"));
        application.setRecordedAt(dateTime(rs.getTimestamp("recorded_at")));
        return application;
    }
    public static Integer integer(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }
    public static LocalDateTime dateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
