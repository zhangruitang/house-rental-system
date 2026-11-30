package org.example.houserentalsystem.repo;

import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.Role;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 数据访问接口。当前由 MemoryStore 提供演示数据，
 * 数据库连通后新增 JdbcStore 实现同一接口，界面层不需要改动。
 */
public interface DataStore {

    // ---------- 账户与登录 ----------

    Account authenticate(String loginName, String plainPassword) throws BusinessException;

    Account register(Role role, Account form, String plainPassword) throws BusinessException;

    List<Account> accounts();

    List<Account> accounts(Role role);

    Account accountById(int accountId);

    Account accountByIdNo(String idNo);

    void saveAccount(Account account, String plainPassword, boolean create) throws BusinessException;

    void deleteAccount(int accountId) throws BusinessException;

    // ---------- 租赁公司 ----------

    List<Company> companies();

    Company company(String companyNo);

    void saveCompany(Company company, boolean create) throws BusinessException;

    void deleteCompany(String companyNo) throws BusinessException;

    // ---------- 房产 ----------

    List<Property> properties();

    Property property(String unitNo);

    void saveProperty(Property property, boolean create) throws BusinessException;

    void deleteProperty(String unitNo) throws BusinessException;

    // ---------- 申请、审核、成交 ----------

    List<Application> applications();

    Application application(long appId);

    List<Application> applicationsOfTenant(int tenantId);

    List<Application> applicationsOfLandlord(int landlordId);

    /** 当前受托房产上已通过待成交的申请，以及本人经办的成交历史。 */
    List<Application> applicationsOfAgent(int agentId);

    long submitApplication(int tenantId, String unitNo, LocalDate startOn, LocalDate endOn)
            throws BusinessException;

    void reviewApplication(int landlordId, long appId, boolean approve) throws BusinessException;

    void recordLease(int agentId, long appId, BigDecimal dealRent) throws BusinessException;
}