package org.example.houserentalsystem.repo;

import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.PropertyKind;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.util.PasswordUtil;
import org.example.houserentalsystem.util.TimeUtil;
import org.example.houserentalsystem.util.Validators;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 内存数据实现：在数据库连通前承担全部业务规则，接口与将来的 JdbcStore 一致。
 * 演示账号统一口令 12345678，其余测试人员共用同一口令。
 */
public class MemoryStore implements DataStore {

    private static final String DEMO_PASSWORD = "12345678";
    private static final String DEMO_HASH = PasswordUtil.hash(DEMO_PASSWORD);

    private final List<Account> accounts = new ArrayList<>();
    private final List<Company> companies = new ArrayList<>();
    private final List<Property> properties = new ArrayList<>();
    private final List<Application> applications = new ArrayList<>();
    private long nextAppId = 1;

    public MemoryStore() {
        seed();
    }

    // ==================== 账户 ====================

    @Override
    public Account authenticate(String loginName, String plainPassword) throws BusinessException {
        Account found = accounts.stream()
                .filter(a -> a.getLoginName().equalsIgnoreCase(loginName == null ? "" : loginName.trim()))
                .findFirst()
                .orElse(null);
        if (found == null || !PasswordUtil.verify(plainPassword, found.getPasswordHash())) {
            throw new BusinessException("登录名或密码不正确");
        }
        return copy(found);
    }

    @Override
    public Account register(Role role, Account form, String plainPassword) throws BusinessException {
        if (role != Role.TENANT && role != Role.LANDLORD) {
            throw new BusinessException("自助注册只开放租客和房东");
        }
        Account account = new Account();
        account.setRole(role);
        account.setLoginName(form.getLoginName());
        account.setIdNo(form.getIdNo());
        account.setFullName(form.getFullName());
        account.setSex(form.getSex());
        account.setPhone(form.getPhone());
        saveAccount(account, plainPassword, true);
        return copy(accounts.get(accounts.size() - 1));
    }

    @Override
    public List<Account> accounts() {
        return accounts.stream().map(this::copy).toList();
    }

    @Override
    public List<Account> accounts(Role role) {
        return accounts.stream().filter(a -> a.getRole() == role).map(this::copy).toList();
    }

    @Override
    public Account accountById(int accountId) {
        return accounts.stream().filter(a -> a.getAccountId() == accountId)
                .findFirst().map(this::copy).orElse(null);
    }

    @Override
    public Account accountByIdNo(String idNo) {
        if (idNo == null) {
            return null;
        }
        return accounts.stream().filter(a -> idNo.trim().equals(a.getIdNo()))
                .findFirst().map(this::copy).orElse(null);
    }

    @Override
    public void saveAccount(Account account, String plainPassword, boolean create) throws BusinessException {
        String error = Validators.loginName(account.getLoginName());
        if (error == null && account.getRole() != Role.ADMIN) {
            error = Validators.firstError(
                    Validators.text(account.getFullName(), "姓名", 80),
                    Validators.identity(account.getIdNo()),
                    Validators.sex(account.getSex()),
                    Validators.phone(account.getPhone()));
        }
        if (error == null && account.getRole() == Role.AGENT) {
            error = Validators.firstError(
                    Validators.staffNo(account.getStaffNo()),
                    account.getCompanyNo() == null ? "请选择所属租赁公司"
                            : company(account.getCompanyNo()) == null ? "所属租赁公司不存在" : null);
        }
        if (error == null && (create || (plainPassword != null && !plainPassword.isBlank()))) {
            error = Validators.password(plainPassword);
        }
        if (error != null) {
            throw new BusinessException(error);
        }

        String login = account.getLoginName().trim();
        boolean loginTaken = accounts.stream().anyMatch(a -> a != current(account)
                && a.getLoginName().equalsIgnoreCase(login));
        if (loginTaken) {
            throw new BusinessException("登录名已存在");
        }
        if (account.getRole() != Role.ADMIN && account.getIdNo() != null) {
            boolean idTaken = accounts.stream().anyMatch(a -> a != current(account)
                    && account.getIdNo().equals(a.getIdNo()));
            if (idTaken) {
                throw new BusinessException("身份证号已存在");
            }
        }
        if (account.getRole() == Role.AGENT) {
            boolean staffTaken = accounts.stream().anyMatch(a -> a != current(account)
                    && a.getRole() == Role.AGENT
                    && Objects.equals(a.getStaffNo(), account.getStaffNo()));
            if (staffTaken) {
                throw new BusinessException("中介人员编号已存在");
            }
        }

        account.setLoginName(login);
        if (account.getRole() == Role.ADMIN) {
            account.setIdNo(null);
            account.setSex(null);
            account.setPhone(null);
            account.setStaffNo(null);
            account.setCompanyNo(null);
        } else if (account.getRole() != Role.AGENT) {
            account.setStaffNo(null);
            account.setCompanyNo(null);
        }

        if (create) {
            account.setAccountId(nextAccountId());
            account.setPasswordHash(PasswordUtil.hash(plainPassword));
            accounts.add(account);
        } else {
            Account existing = current(account);
            if (existing == null) {
                throw new BusinessException("账户不存在");
            }
            if (plainPassword != null && !plainPassword.isBlank()) {
                existing.setPasswordHash(PasswordUtil.hash(plainPassword));
            }
            existing.setLoginName(account.getLoginName());
            existing.setRole(account.getRole());
            existing.setIdNo(account.getIdNo());
            existing.setFullName(account.getFullName());
            existing.setSex(account.getSex());
            existing.setPhone(account.getPhone());
            existing.setStaffNo(account.getStaffNo());
            existing.setCompanyNo(account.getCompanyNo());
        }
    }

    @Override
    public void deleteAccount(int accountId) throws BusinessException {
        Account account = currentById(accountId);
        if (account == null) {
            throw new BusinessException("账户不存在");
        }
        boolean referenced = properties.stream()
                .anyMatch(p -> p.getOwnerId() == accountId || p.getAgentId() == accountId)
                || applications.stream().anyMatch(a -> a.getTenantId() == accountId
                || Objects.equals(a.getReviewerId(), accountId)
                || Objects.equals(a.getRecordedBy(), accountId));
        if (referenced) {
            throw new BusinessException("该账户已有关联房产或业务记录，不能删除");
        }
        if (account.getRole() == Role.ADMIN && accounts.stream()
                .filter(a -> a.getRole() == Role.ADMIN).count() <= 1) {
            throw new BusinessException("系统至少保留一名管理员");
        }
        accounts.remove(account);
    }

    private Account current(Account candidate) {
        return candidate.getAccountId() == 0 ? null : currentById(candidate.getAccountId());
    }

    private Account currentById(int accountId) {
        return accounts.stream().filter(a -> a.getAccountId() == accountId).findFirst().orElse(null);
    }

    private int nextAccountId() {
        return accounts.stream().mapToInt(Account::getAccountId).max().orElse(0) + 1;
    }

    // ==================== 公司 ====================

    @Override
    public List<Company> companies() {
        return companies.stream().map(this::copy).toList();
    }

    @Override
    public Company company(String companyNo) {
        return companies.stream().filter(c -> c.getCompanyNo().equals(companyNo))
                .findFirst().map(this::copy).orElse(null);
    }

    @Override
    public void saveCompany(Company company, boolean create) throws BusinessException {
        String error = Validators.firstError(
                Validators.companyNo(company.getCompanyNo()),
                Validators.text(company.getCompanyName(), "公司名称", 120),
                Validators.text(company.getLegalName(), "法人姓名", 80),
                Validators.phone(company.getPhone()));
        if (error != null) {
            throw new BusinessException(error);
        }
        Company existing = companies.stream()
                .filter(c -> c.getCompanyNo().equals(company.getCompanyNo())).findFirst().orElse(null);
        if (create && existing != null) {
            throw new BusinessException("公司编号已存在");
        }
        if (!create && existing == null) {
            throw new BusinessException("公司不存在");
        }
        boolean nameTaken = companies.stream().anyMatch(c -> c != existing
                && c.getCompanyName().equalsIgnoreCase(company.getCompanyName().trim()));
        if (nameTaken) {
            throw new BusinessException("公司名称已存在");
        }
        Company target = create ? new Company() : existing;
        target.setCompanyNo(company.getCompanyNo().trim());
        target.setCompanyName(company.getCompanyName().trim());
        target.setLegalName(company.getLegalName().trim());
        target.setPhone(company.getPhone().trim());
        target.setIntro(company.getIntro() == null ? "" : company.getIntro().trim());
        if (create) {
            companies.add(target);
        }
    }

    @Override
    public void deleteCompany(String companyNo) throws BusinessException {
        if (accounts.stream().anyMatch(a -> a.getRole() == Role.AGENT
                && companyNo.equals(a.getCompanyNo()))) {
            throw new BusinessException("该公司仍有中介人员，不能删除");
        }
        companies.removeIf(c -> c.getCompanyNo().equals(companyNo));
    }

    // ==================== 房产 ====================

    @Override
    public List<Property> properties() {
        return properties.stream().map(Property::copy).toList();
    }

    @Override
    public Property property(String unitNo) {
        return properties.stream().filter(p -> p.getUnitNo().equals(unitNo))
                .findFirst().map(Property::copy).orElse(null);
    }

    @Override
    public void saveProperty(Property property, boolean create) throws BusinessException {
        String error = Validators.firstError(
                Validators.unitNo(property.getUnitNo()),
                Validators.text(property.getLocation(), "完整位置", 240),
                Validators.text(property.getLayoutName(), "户型", 50),
                Validators.positive(property.getAreaM2(), "面积"),
                Validators.positive(property.getAskRent(), "挂牌月租"),
                property.getKind() == null ? "请选择房产性质" : null);
        if (error != null) {
            throw new BusinessException(error);
        }
        Account owner = accountById(property.getOwnerId());
        if (owner == null || owner.getRole() != Role.LANDLORD) {
            throw new BusinessException("房东不存在或不是房东身份");
        }
        Account agent = accountById(property.getAgentId());
        if (agent == null || agent.getRole() != Role.AGENT) {
            throw new BusinessException("受托中介不存在或不是中介身份");
        }
        Property existing = properties.stream()
                .filter(p -> p.getUnitNo().equals(property.getUnitNo())).findFirst().orElse(null);
        if (create && existing != null) {
            throw new BusinessException("房产编号已存在");
        }
        if (!create && existing == null) {
            throw new BusinessException("房产不存在");
        }
        if (!create && existing.getOwnerId() != property.getOwnerId()
                && applications.stream().anyMatch(a -> a.getUnitNo().equals(property.getUnitNo()))) {
            throw new BusinessException("已有申请记录的房产不能更换房东");
        }
        Property target = create ? new Property() : existing;
        target.setUnitNo(property.getUnitNo().trim());
        target.setOwnerId(property.getOwnerId());
        target.setAgentId(property.getAgentId());
        target.setLayoutName(property.getLayoutName().trim());
        target.setAreaM2(property.getAreaM2().setScale(2, RoundingMode.HALF_UP));
        target.setKind(property.getKind());
        target.setAskRent(property.getAskRent().setScale(2, RoundingMode.HALF_UP));
        target.setLocation(property.getLocation().trim());
        if (create) {
            properties.add(target);
        }
    }

    @Override
    public void deleteProperty(String unitNo) throws BusinessException {
        boolean used = applications.stream().anyMatch(a -> a.getUnitNo().equals(unitNo));
        if (used) {
            throw new BusinessException("该房源已有申请或成交记录，不能删除");
        }
        properties.removeIf(p -> p.getUnitNo().equals(unitNo));
    }

    // ==================== 申请、审核、成交 ====================

    @Override
    public List<Application> applications() {
        return applications.stream().map(Application::copy).toList();
    }

    @Override
    public Application application(long appId) {
        return applications.stream().filter(a -> a.getAppId() == appId)
                .findFirst().map(Application::copy).orElse(null);
    }

    @Override
    public List<Application> applicationsOfTenant(int tenantId) {
        return applications.stream().filter(a -> a.getTenantId() == tenantId)
                .sorted(Comparator.comparing(Application::getAppliedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(Application::copy).toList();
    }

    @Override
    public List<Application> applicationsOfLandlord(int landlordId) {
        List<String> units = properties.stream().filter(p -> p.getOwnerId() == landlordId)
                .map(Property::getUnitNo).toList();
        return applications.stream().filter(a -> units.contains(a.getUnitNo()))
                .sorted(Comparator.comparing(Application::getAppliedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(Application::copy).toList();
    }

    @Override
    public List<Application> applicationsOfAgent(int agentId) {
        List<String> units = properties.stream().filter(p -> p.getAgentId() == agentId)
                .map(Property::getUnitNo).toList();
        return applications.stream().filter(a ->
                        (a.getProgress() == Progress.APPROVED && units.contains(a.getUnitNo()))
                                || (a.getProgress() == Progress.LEASED
                                && Objects.equals(a.getRecordedBy(), agentId)))
                .sorted(Comparator.comparing(Application::getAppliedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(Application::copy).toList();
    }

    @Override
    public long submitApplication(int tenantId, String unitNo, LocalDate startOn, LocalDate endOn)
            throws BusinessException {
        Account tenant = accountById(tenantId);
        if (tenant == null || tenant.getRole() != Role.TENANT) {
            throw new BusinessException("需要租客身份才能提交申请");
        }
        Property property = property(unitNo);
        if (property == null) {
            throw new BusinessException("房源不存在");
        }
        String error = Validators.dateRange(startOn, endOn);
        if (error != null) {
            throw new BusinessException(error);
        }
        boolean duplicate = applications.stream().anyMatch(a -> a.getUnitNo().equals(unitNo)
                && a.getTenantId() == tenantId
                && startOn.equals(a.getStartOn()) && endOn.equals(a.getEndOn()));
        if (duplicate) {
            throw new BusinessException("同一房源、同一租期你已经提交过申请");
        }
        boolean occupied = applications.stream().anyMatch(a -> a.getProgress() == Progress.LEASED
                && a.getUnitNo().equals(unitNo)
                && startOn.isBefore(a.getEndOn()) && a.getStartOn().isBefore(endOn));
        if (occupied) {
            throw new BusinessException("该租期已被成交记录占用");
        }
        Application application = new Application();
        application.setAppId(nextAppId++);
        application.setUnitNo(unitNo);
        application.setTenantId(tenantId);
        application.setStartOn(startOn);
        application.setEndOn(endOn);
        application.setQuotedRent(property.getAskRent());
        application.setAppliedAt(TimeUtil.nowUtc());
        application.setProgress(Progress.PENDING);
        applications.add(application);
        return application.getAppId();
    }

    @Override
    public void reviewApplication(int landlordId, long appId, boolean approve) throws BusinessException {
        Application application = applications.stream().filter(a -> a.getAppId() == appId)
                .findFirst().orElse(null);
        if (application == null) {
            throw new BusinessException("申请不存在");
        }
        if (application.getProgress() != Progress.PENDING) {
            throw new BusinessException("该申请已经审核过");
        }
        Property property = property(application.getUnitNo());
        if (property == null || property.getOwnerId() != landlordId) {
            throw new BusinessException("只能审核本人房产的申请");
        }
        application.setProgress(approve ? Progress.APPROVED : Progress.REJECTED);
        application.setReviewerId(landlordId);
        application.setReviewAt(TimeUtil.nowUtc());
    }

    @Override
    public void recordLease(int agentId, long appId, BigDecimal dealRent) throws BusinessException {
        Application application = applications.stream().filter(a -> a.getAppId() == appId)
                .findFirst().orElse(null);
        if (application == null) {
            throw new BusinessException("申请不存在");
        }
        if (application.getProgress() != Progress.APPROVED) {
            throw new BusinessException("只有已通过审核的申请才能登记成交");
        }
        Property property = property(application.getUnitNo());
        if (property == null || property.getAgentId() != agentId) {
            throw new BusinessException("只能登记本人当前受托房源的成交");
        }
        if (dealRent == null || dealRent.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("成交月租必须大于 0");
        }
        boolean overlap = applications.stream().anyMatch(a -> a.getAppId() != appId
                && a.getProgress() == Progress.LEASED
                && a.getUnitNo().equals(application.getUnitNo())
                && application.getStartOn().isBefore(a.getEndOn())
                && a.getStartOn().isBefore(application.getEndOn()));
        if (overlap) {
            throw new BusinessException("同一房产的成交租期不能重叠");
        }
        application.setProgress(Progress.LEASED);
        application.setDealRent(dealRent.setScale(2, RoundingMode.HALF_UP));
        application.setRecordedBy(agentId);
        application.setRecordedAt(TimeUtil.nowUtc());
    }

    // ==================== 演示数据 ====================

    private void seed() {
        companies.add(company("00000001", "天津安居租赁有限公司", "陈文", "02212345678", "以整租住宅与公寓为主营方向的虚构演示公司。"));
        companies.add(company("00000002", "海河家园租赁有限公司", "林思齐", "02212345679", "覆盖市区与环城片区的虚构演示公司。"));
        companies.add(company("00000003", "学府宜居租赁有限公司", "沈知远", "02212345680", "面向高校周边租赁市场的虚构演示公司。"));

        account(1, Role.TENANT, "tenant", "徐知夏", "120101199001010001", "女", "13800000001", null, null);
        account(2, Role.LANDLORD, "landlord", "陆嘉宁", "120101199001010002", "女", "13800000002", null, null);
        account(3, Role.AGENT, "agent", "周亭", "120101199001010003", "男", "13800000003", "1001", "00000001");
        account(4, Role.ADMIN, "admin", "系统管理员", null, null, null, null, null);
        account(5, Role.LANDLORD, "landlord_tang", "唐书言", "120101199001010005", "男", "13800000005", null, null);
        account(6, Role.LANDLORD, "landlord_su", "苏明远", "120101199001010006", "男", "13800000006", null, null);
        account(7, Role.AGENT, "agent_lin", "林青禾", "120101199001010007", "女", "13800000007", "1002", "00000002");
        account(8, Role.AGENT, "agent_chen", "陈予宁", "120101199001010008", "女", "13800000008", "1003", "00000003");
        account(9, Role.TENANT, "tenant_lin", "林子安", "120101199001010009", "男", "13800000009", null, null);
        account(10, Role.TENANT, "tenant_shen", "沈嘉禾", "120101199001010010", "女", "13800000010", null, null);
        account(11, Role.TENANT, "tenant_gu", "顾明轩", "120101199001010011", "男", "13800000011", null, null);
        account(12, Role.TENANT, "tenant_xu", "许清和", "120101199001010012", "女", "13800000012", null, null);
        account(13, Role.TENANT, "tenant_cheng", "程思远", "120101199001010013", "男", "13800000013", null, null);
        account(14, Role.TENANT, "tenant_ye", "叶知秋", "120101199001010014", "女", "13800000014", null, null);

        property("081000001", 2, 3, "两室一厅", 68.0, PropertyKind.RESIDENTIAL, 2900, "南开区白堤路30号2单元301室");
        property("081000002", 2, 3, "三室两厅", 109.7, PropertyKind.RESIDENTIAL, 4600, "南开区白堤路33号3单元301室");
        property("081000003", 2, 3, "两室一厅", 73.2, PropertyKind.RESIDENTIAL, 3800, "和平区成都道37号2单元401室");
        property("081000004", 2, 3, "一室一厅", 38.4, PropertyKind.APARTMENT, 1600, "和平区成都道40号3单元401室");
        property("081000005", 2, 3, "两室一厅", 61.1, PropertyKind.APARTMENT, 2600, "河西区友谊路12号1单元501室");
        property("081000006", 2, 3, "两室一厅", 74.6, PropertyKind.RESIDENTIAL, 3200, "河西区友谊路15号2单元601室");
        property("081000007", 2, 3, "三室两厅", 114.9, PropertyKind.RESIDENTIAL, 6000, "南开区学府西路8号3单元701室");
        property("081000008", 2, 3, "两室一厅", 72.0, PropertyKind.RESIDENTIAL, 3600, "南开区学府西路10号1单元801室");
        property("081000009", 2, 3, "一室一厅", 42.5, PropertyKind.APARTMENT, 2100, "和平区南京路88号2单元902室");
        property("081000010", 2, 3, "开放式", 156.8, PropertyKind.COMMERCIAL, 7900, "和平区南京路90号1层商铺");
        property("081000011", 2, 3, "两室一厅", 66.3, PropertyKind.APARTMENT, 3500, "河西区友谊路20号3单元1001室");
        property("081000012", 2, 3, "三室两厅", 118.0, PropertyKind.RESIDENTIAL, 5200, "南开区白堤路40号4单元1101室");
        property("081000013", 5, 7, "两室一厅", 70.5, PropertyKind.RESIDENTIAL, 3100, "河东区津塘路18号1单元201室");
        property("081000014", 5, 7, "一室一厅", 39.0, PropertyKind.APARTMENT, 1700, "河东区津塘路20号2单元301室");
        property("081000015", 5, 7, "三室两厅", 112.4, PropertyKind.RESIDENTIAL, 5800, "河北区金钟河大街66号3单元401室");
        property("081000016", 5, 7, "两室一厅", 64.8, PropertyKind.APARTMENT, 2800, "河北区金钟河大街68号4单元501室");
        property("081000017", 5, 7, "开放式", 188.0, PropertyKind.COMMERCIAL, 9200, "红桥区芥园道12号1层商铺");
        property("081000018", 5, 7, "两室一厅", 76.0, PropertyKind.RESIDENTIAL, 3400, "红桥区芥园道15号5单元601室");
        property("081000019", 6, 8, "两室一厅", 69.9, PropertyKind.RESIDENTIAL, 3000, "西青区学府西路21号1单元302室");
        property("081000020", 6, 8, "三室两厅", 121.6, PropertyKind.RESIDENTIAL, 5600, "西青区学府西路23号2单元402室");
        property("081000021", 6, 8, "一室一厅", 36.0, PropertyKind.APARTMENT, 1500, "西青区学府西路25号3单元502室");
        property("081000022", 6, 8, "两室一厅", 63.5, PropertyKind.APARTMENT, 2700, "津南区雅观路8号1单元602室");
        property("081000023", 6, 8, "开放式", 142.0, PropertyKind.COMMERCIAL, 6800, "津南区雅观路10号1层商铺");
        property("081000024", 6, 8, "两室一厅", 71.8, PropertyKind.RESIDENTIAL, 3300, "津南区雅观路12号2单元702室");
        property("081000025", 5, 3, "两室一厅", 67.0, PropertyKind.RESIDENTIAL, 3000, "北辰区京津路30号1单元203室");
        property("081000026", 5, 3, "三室两厅", 108.0, PropertyKind.RESIDENTIAL, 4900, "北辰区京津路32号2单元303室");
        property("081000027", 5, 3, "一室一厅", 41.0, PropertyKind.APARTMENT, 1900, "北辰区京津路34号3单元403室");
        property("081000028", 6, 7, "两室一厅", 72.6, PropertyKind.RESIDENTIAL, 3200, "东丽区先锋路16号1单元504室");
        property("081000029", 6, 7, "三室两厅", 116.0, PropertyKind.RESIDENTIAL, 5400, "东丽区先锋路18号2单元604室");
        property("081000030", 6, 7, "两室一厅", 62.0, PropertyKind.APARTMENT, 2500, "东丽区先锋路20号3单元704室");

        // 待审核
        app("081000001", 1, 10, 375, -2, Progress.PENDING, null, null, null);
        app("081000006", 1, 30, 395, -1, Progress.PENDING, null, null, null);
        app("081000009", 10, 20, 385, -3, Progress.PENDING, null, null, null);
        app("081000012", 13, 15, 380, -4, Progress.PENDING, null, null, null);
        app("081000013", 9, 25, 390, -5, Progress.PENDING, null, null, null);
        app("081000017", 1, 12, 377, -6, Progress.PENDING, null, null, null);
        app("081000019", 13, 18, 383, -2, Progress.PENDING, null, null, null);
        app("081000023", 10, 22, 387, -7, Progress.PENDING, null, null, null);
        app("081000025", 14, 28, 393, -3, Progress.PENDING, null, null, null);
        app("081000028", 10, 26, 391, -4, Progress.PENDING, null, null, null);
        app("081000001", 13, 40, 405, -8, Progress.PENDING, null, null, null);
        app("081000002", 14, 45, 410, -9, Progress.PENDING, null, null, null);

        // 已通过待成交
        app("081000002", 9, 20, 385, -8, Progress.APPROVED, -6, null, null);
        app("081000007", 1, 40, 405, -4, Progress.APPROVED, -2, null, null);
        app("081000014", 10, 18, 383, -7, Progress.APPROVED, -5, null, null);
        app("081000018", 9, 35, 400, -6, Progress.APPROVED, -4, null, null);
        app("081000020", 14, 30, 395, -5, Progress.APPROVED, -3, null, null);
        app("081000026", 1, 50, 415, -6, Progress.APPROVED, -3, null, null);

        // 已拒绝
        app("081000005", 12, 15, 380, -9, Progress.REJECTED, -7, null, null);
        app("081000010", 11, 12, 377, -10, Progress.REJECTED, -8, null, null);
        app("081000016", 12, 20, 385, -11, Progress.REJECTED, -9, null, null);
        app("081000022", 12, 25, 390, -12, Progress.REJECTED, -10, null, null);
        app("081000027", 9, 18, 383, -13, Progress.REJECTED, -11, null, null);

        // 已成交：正在租住
        app("081000003", 10, -45, 320, -60, Progress.LEASED, -58, -55, "3700");
        app("081000011", 12, -20, 345, -35, Progress.LEASED, -33, -30, "5000");
        app("081000015", 11, -10, 355, -25, Progress.LEASED, -23, -20, "3100");
        app("081000021", 12, -70, 295, -85, Progress.LEASED, -83, -80, "2500");
        app("081000030", 12, -120, 245, -135, Progress.LEASED, -133, -130, "4300");

        // 已成交：等待起租
        app("081000004", 11, 25, 390, -5, Progress.LEASED, -4, -3, "1550");
        app("081000024", 13, 15, 380, -6, Progress.LEASED, -5, -4, "3200");

        // 已成交：租期结束
        app("081000008", 9, -400, -35, -420, Progress.LEASED, -418, -415, "4500");
        app("081000029", 14, -300, -40, -320, Progress.LEASED, -318, -315, "5100");
    }

    private void account(int id, Role role, String login, String name, String idNo,
                         String sex, String phone, String staffNo, String companyNo) {
        Account account = new Account();
        account.setAccountId(id);
        account.setRole(role);
        account.setLoginName(login);
        account.setPasswordHash(DEMO_HASH);
        account.setFullName(name);
        account.setIdNo(idNo);
        account.setSex(sex);
        account.setPhone(phone);
        account.setStaffNo(staffNo);
        account.setCompanyNo(companyNo);
        accounts.add(account);
    }

    private Company company(String no, String name, String legal, String phone, String intro) {
        Company company = new Company();
        company.setCompanyNo(no);
        company.setCompanyName(name);
        company.setLegalName(legal);
        company.setPhone(phone);
        company.setIntro(intro);
        return company;
    }

    private void property(String unitNo, int ownerId, int agentId, String layout, double area,
                          PropertyKind kind, double rent, String location) {
        Property property = new Property();
        property.setUnitNo(unitNo);
        property.setOwnerId(ownerId);
        property.setAgentId(agentId);
        property.setLayoutName(layout);
        property.setAreaM2(BigDecimal.valueOf(area));
        property.setKind(kind);
        property.setAskRent(BigDecimal.valueOf(rent));
        property.setLocation(location);
        properties.add(property);
    }

    /**
     * @param startOffset   起租日相对今天的天数
     * @param endOffset     退租日相对今天的天数
     * @param appliedOffset 申请时间相对现在的天数
     * @param reviewOffset  审核时间相对现在的天数，null 表示未审核
     * @param recordOffset  登记时间相对现在的天数，null 表示未成交
     */
    private void app(String unitNo, int tenantId, int startOffset, int endOffset, int appliedOffset,
                     Progress progress, Integer reviewOffset, Integer recordOffset, String dealRent) {
        Property property = properties.stream().filter(p -> p.getUnitNo().equals(unitNo))
                .findFirst().orElseThrow();
        LocalDate today = TimeUtil.today();
        Application application = new Application();
        application.setAppId(nextAppId++);
        application.setUnitNo(unitNo);
        application.setTenantId(tenantId);
        application.setStartOn(today.plusDays(startOffset));
        application.setEndOn(today.plusDays(endOffset));
        application.setQuotedRent(property.getAskRent());
        application.setAppliedAt(TimeUtil.nowUtc().plusDays(appliedOffset));
        application.setProgress(progress);
        if (reviewOffset != null) {
            application.setReviewerId(property.getOwnerId());
            application.setReviewAt(TimeUtil.nowUtc().plusDays(reviewOffset));
        }
        if (recordOffset != null) {
            application.setRecordedBy(property.getAgentId());
            application.setRecordedAt(TimeUtil.nowUtc().plusDays(recordOffset));
            application.setDealRent(new BigDecimal(dealRent));
        }
        applications.add(application);
    }

    // ==================== 复制 ====================

    private Account copy(Account source) {
        Account copy = new Account();
        copy.setAccountId(source.getAccountId());
        copy.setLoginName(source.getLoginName());
        copy.setPasswordHash(source.getPasswordHash());
        copy.setRole(source.getRole());
        copy.setIdNo(source.getIdNo());
        copy.setFullName(source.getFullName());
        copy.setSex(source.getSex());
        copy.setPhone(source.getPhone());
        copy.setStaffNo(source.getStaffNo());
        copy.setCompanyNo(source.getCompanyNo());
        return copy;
    }

    private Company copy(Company source) {
        Company copy = new Company();
        copy.setCompanyNo(source.getCompanyNo());
        copy.setCompanyName(source.getCompanyName());
        copy.setLegalName(source.getLegalName());
        copy.setPhone(source.getPhone());
        copy.setIntro(source.getIntro());
        return copy;
    }
}