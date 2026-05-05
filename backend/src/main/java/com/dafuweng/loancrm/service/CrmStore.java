package com.dafuweng.loancrm.service;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CrmStore {
    private static final Logger log = LoggerFactory.getLogger(CrmStore.class);

    private static final String SUPER_ADMIN = "SUPER_ADMIN";
    private static final String ADMIN = "ADMIN";
    private static final String GENERAL_MANAGER = "GENERAL_MANAGER";
    private static final String WAR_DIRECTOR = "WAR_DIRECTOR";
    private static final String DEPARTMENT_MANAGER = "DEPARTMENT_MANAGER";
    private static final String SALES_REP = "SALES_REP";
    private static final String FINANCE_MANAGER = "FINANCE_MANAGER";
    private static final String FINANCE_SPECIALIST = "FINANCE_SPECIALIST";
    private static final String ACCOUNTANT = "ACCOUNTANT";

    private final Map<String, Object> params = row("unsignedPoolDays", 7, "serviceFeeRate", "0.03", "commissionRate", "0.025");
    private final List<Map<String, Object>> warZones = new ArrayList<>();
    private final List<Map<String, Object>> departments = new ArrayList<>();
    private final List<Map<String, Object>> users = new ArrayList<>();
    private final List<Map<String, Object>> products = new ArrayList<>();
    private final List<Map<String, Object>> banks = new ArrayList<>();
    private final List<Map<String, Object>> customers = new ArrayList<>();
    private final List<Map<String, Object>> intentions = new ArrayList<>();
    private final List<Map<String, Object>> negotiations = new ArrayList<>();
    private final List<Map<String, Object>> contracts = new ArrayList<>();
    private final List<Map<String, Object>> financeCases = new ArrayList<>();
    private final List<Map<String, Object>> serviceFees = new ArrayList<>();
    private final List<Map<String, Object>> workLogs = new ArrayList<>();
    private final List<Map<String, Object>> transfers = new ArrayList<>();
    private final Map<String, String> captchas = new LinkedHashMap<>();
    private final Map<String, String> tokens = new LinkedHashMap<>();
    private final Random random = new Random();
    private final CrmRepository repository;

    @Value("${app.qwen.api-key:}")
    private String qwenApiKey;

    @Value("${app.qwen.base-url:https://dashscope.aliyuncs.com/compatible-mode/v1}")
    private String qwenBaseUrl;

    @Value("${app.qwen.model:qwen-plus}")
    private String qwenModel;

    public CrmStore(CrmRepository repository) {
        this.repository = repository;
    }

    @PostConstruct
    public synchronized void seed() {
        if (loadSnapshot()) {
            ensureDataDefaults();
            persist();
            return;
        }
        if (!users.isEmpty()) {
            return;
        }

        warZones.add(row("id", "wz-east", "name", "第一战区", "directorId", "u-director-east"));
        warZones.add(row("id", "wz-west", "name", "第二战区", "directorId", "u-director-west"));

        users.add(row("id", "u-admin", "name", "系统管理员", "role", ADMIN));
        users.add(row("id", "u-gm", "name", "总经理", "role", GENERAL_MANAGER));
        users.add(row("id", "u-director-east", "name", "第一战区总监", "role", WAR_DIRECTOR, "warZoneId", "wz-east"));
        users.add(row("id", "u-director-west", "name", "第二战区总监", "role", WAR_DIRECTOR, "warZoneId", "wz-west"));
        users.add(row("id", "u-finance-manager", "name", "金融部经理", "role", FINANCE_MANAGER));
        users.add(row("id", "u-finance-1", "name", "金融专员A", "role", FINANCE_SPECIALIST));
        users.add(row("id", "u-finance-2", "name", "金融专员B", "role", FINANCE_SPECIALIST));
        users.add(row("id", "u-accountant", "name", "服务费会计", "role", ACCOUNTANT));

        for (int i = 1; i <= 8; i++) {
            String warZoneId = i <= 4 ? "wz-east" : "wz-west";
            String departmentId = "dept-" + i;
            departments.add(row("id", departmentId, "name", "销售" + i + "部", "warZoneId", warZoneId, "managerId", "u-manager-" + i));
            users.add(row("id", "u-manager-" + i, "name", "销售" + i + "部经理", "role", DEPARTMENT_MANAGER, "departmentId", departmentId, "warZoneId", warZoneId));
            users.add(row("id", "u-rep-" + i + "-a", "name", "销售" + i + "部销售A", "role", SALES_REP, "departmentId", departmentId, "warZoneId", warZoneId));
            users.add(row("id", "u-rep-" + i + "-b", "name", "销售" + i + "部销售B", "role", SALES_REP, "departmentId", departmentId, "warZoneId", warZoneId));
        }

        products.add(row("id", "prod-tax", "name", "税票贷", "bankScope", "企业", "maxAmount", "2000000"));
        products.add(row("id", "prod-mortgage", "name", "抵押经营贷", "bankScope", "个人/企业", "maxAmount", "5000000"));
        products.add(row("id", "prod-credit", "name", "信用周转贷", "bankScope", "个人", "maxAmount", "500000"));

        ensureBankDefaults();

        customers.add(row("id", "cust-001", "type", "个人", "name", "张明", "phone", "13800010001", "idNo", "330102198906010011",
                "companyName", "", "licenseNo", "", "source", "电话开发", "ownerId", "u-rep-1-a", "departmentId", "dept-1",
                "warZoneId", "wz-east", "status", "意向", "createdAt", daysAgo(5), "updatedAt", daysAgo(1), "lastContactAt", daysAgo(1),
                "poolReason", "", "comments", new ArrayList<Map<String, Object>>()));
        customers.add(row("id", "cust-002", "type", "企业", "name", "李娜", "phone", "13800010002", "idNo", "",
                "companyName", "杭州启航贸易有限公司", "licenseNo", "91330100MA2BTEST01", "source", "客户转介绍", "ownerId", "u-rep-2-a",
                "departmentId", "dept-2", "warZoneId", "wz-east", "status", "已签约", "createdAt", daysAgo(9), "updatedAt", daysAgo(2),
                "lastContactAt", daysAgo(2), "poolReason", "", "comments", new ArrayList<Map<String, Object>>()));
        customers.add(row("id", "cust-003", "type", "个人", "name", "王强", "phone", "13800010003", "idNo", "330102199202020033",
                "companyName", "", "licenseNo", "", "source", "电话开发", "ownerId", "u-rep-5-a", "departmentId", "dept-5",
                "warZoneId", "wz-west", "status", "已放款", "createdAt", daysAgo(15), "updatedAt", daysAgo(1), "lastContactAt", daysAgo(1),
                "poolReason", "", "comments", new ArrayList<>(List.of(row("byUserId", "u-manager-5", "content", "回款意愿好，可维护二次贷款。", "at", daysAgo(1))))));
        customers.add(row("id", "cust-004", "type", "企业", "name", "陈佳", "phone", "13800010004", "idNo", "",
                "companyName", "宁波晨星设备有限公司", "licenseNo", "91330200MA2BTEST02", "source", "电话开发", "ownerId", null,
                "departmentId", null, "warZoneId", null, "status", "公海", "createdAt", daysAgo(20), "updatedAt", daysAgo(8),
                "lastContactAt", daysAgo(8), "poolReason", "超过 7 天未签约", "comments", new ArrayList<Map<String, Object>>()));

        intentions.add(row("id", "intent-001", "customerId", "cust-001", "amount", "300000", "purpose", "个人经营周转",
                "expectedDate", "2026-05-10", "probability", 70, "status", "跟进中", "createdBy", "u-rep-1-a", "createdAt", daysAgo(4)));
        negotiations.add(row("id", "neg-001", "customerId", "cust-001", "actorId", "u-rep-1-a", "method", "电话",
                "result", "有效沟通", "summary", "客户需要 30 万经营周转，可接受先付部分服务费。", "nextAt", "2026-05-02T10:00:00Z", "at", daysAgo(1)));

        contracts.add(row("id", "contract-001", "contractNo", "DFW-20260420-001", "customerId", "cust-002", "ownerId", "u-rep-2-a",
                "departmentId", "dept-2", "warZoneId", "wz-east", "amount", "800000", "status", "已提交金融", "signedAt", daysAgo(2),
                "submittedAt", daysAgo(2), "attachments", new ArrayList<Map<String, Object>>(),
                "serviceFeeExpected", "24000", "serviceFeeReceived", "8000", "createdAt", daysAgo(2), "updatedAt", daysAgo(2)));
        contracts.add(row("id", "contract-002", "contractNo", "DFW-20260412-001", "customerId", "cust-003", "ownerId", "u-rep-5-a",
                "departmentId", "dept-5", "warZoneId", "wz-west", "amount", "500000", "status", "已放款", "signedAt", daysAgo(11),
                "submittedAt", daysAgo(11), "attachments", new ArrayList<Map<String, Object>>(),
                "serviceFeeExpected", "15000", "serviceFeeReceived", "15000", "createdAt", daysAgo(11), "updatedAt", daysAgo(1)));

        financeCases.add(row("id", "case-001", "contractId", "contract-001", "customerId", "cust-002", "status", "银行审批",
                "productId", "prod-tax", "bankId", "bank-hz", "specialistId", "u-finance-1",
                "reviews", new ArrayList<>(List.of(row("actorId", "u-finance-1", "step", "资料初审", "result", "通过", "comment", "资料齐全，建议税票贷。", "at", daysAgo(1)))),
                "disbursement", null, "createdAt", daysAgo(2), "updatedAt", daysAgo(1)));
        financeCases.add(row("id", "case-002", "contractId", "contract-002", "customerId", "cust-003", "status", "已放款",
                "productId", "prod-mortgage", "bankId", "bank-nb", "specialistId", "u-finance-2",
                "reviews", new ArrayList<>(List.of(row("actorId", "u-finance-2", "step", "银行审批", "result", "通过", "comment", "银行批复 48 万。", "at", daysAgo(3)))),
                "disbursement", row("contractAmount", "500000", "approvedAmount", "480000", "bankRef", "BNK20260426001", "releasedAt", daysAgo(1)),
                "createdAt", daysAgo(11), "updatedAt", daysAgo(1)));

        serviceFees.add(row("id", "fee-001", "contractId", "contract-001", "customerId", "cust-002", "phase", "签约预收",
                "amount", "8000", "method", "银行转账", "accountantId", "u-accountant", "receivedAt", daysAgo(2), "remark", "首付款"));
        serviceFees.add(row("id", "fee-002", "contractId", "contract-002", "customerId", "cust-003", "phase", "签约预收",
                "amount", "5000", "method", "银行转账", "accountantId", "u-accountant", "receivedAt", daysAgo(10), "remark", "首付款"));
        serviceFees.add(row("id", "fee-003", "contractId", "contract-002", "customerId", "cust-003", "phase", "放款尾款",
                "amount", "10000", "method", "银行转账", "accountantId", "u-accountant", "receivedAt", daysAgo(1), "remark", "放款后尾款"));

        workLogs.add(row("id", "log-001", "repId", "u-rep-1-a", "date", "2026-04-28", "callCount", 46,
                "validCallCount", 18, "intentionCustomerCount", 3, "meetingCustomerCount", 1, "signedCustomerCount", 0,
                "note", "重点推进张明。", "createdAt", daysAgo(1)));
        ensureDataDefaults();
        persist();
    }

    public synchronized Map<String, Object> bootstrap(String actorId, String authorization) {
        Map<String, Object> currentActor = currentActor(authorization);
        Map<String, Object> actor = scopeActor(currentActor, actorId);
        List<Map<String, Object>> scopedCustomers = customers.stream()
                .filter(customer -> visible(actor, customer))
                .toList();
        Set<String> customerIds = scopedCustomers.stream()
                .map(customer -> text(customer, "id"))
                .collect(Collectors.toSet());
        List<Map<String, Object>> scopedContracts = contracts.stream()
                .filter(contract -> customerIds.contains(text(contract, "customerId")))
                .toList();
        Set<String> contractIds = scopedContracts.stream()
                .map(contract -> text(contract, "id"))
                .collect(Collectors.toSet());
        List<Map<String, Object>> scopedFinanceCases = financeCases.stream()
                .filter(item -> contractIds.contains(text(item, "contractId")))
                .toList();
        List<Map<String, Object>> scopedServiceFees = serviceFees.stream()
                .filter(item -> contractIds.contains(text(item, "contractId")))
                .toList();
        List<Map<String, Object>> scopedIntentions = intentions.stream()
                .filter(item -> customerIds.contains(text(item, "customerId")))
                .toList();
        List<Map<String, Object>> scopedNegotiations = negotiations.stream()
                .filter(item -> customerIds.contains(text(item, "customerId")))
                .toList();
        List<Map<String, Object>> scopedWorkLogs = workLogs.stream()
                .filter(item -> user(text(item, "repId")).map(rep -> visibleRep(actor, rep)).orElse(false))
                .toList();
        List<Map<String, Object>> scopedTransfers = transfers.stream()
                .filter(item -> customerIds.contains(text(item, "customerId")))
                .toList();
        return row(
                "meta", row("name", "大富翁金融服务公司", "time", Instant.now().toString()),
                "systemParams", params,
                "actor", publicUser(actor),
                "users", publicUsers(),
                "warZones", warZones,
                "departments", departments,
                "products", products,
                "banks", banks,
                "dashboard", dashboard(actor),
                "customers", enrichCustomers(scopedCustomers),
                "publicPool", enrichCustomers(customers.stream().filter(customer -> "公海".equals(text(customer, "status"))).toList()),
                "intentions", scopedIntentions,
                "negotiations", scopedNegotiations,
                "contracts", enrichContracts(scopedContracts),
                "financeCases", scopedFinanceCases,
                "serviceFees", scopedServiceFees,
                "workLogs", scopedWorkLogs,
                "transfers", scopedTransfers,
                "reports", performanceRows(actor)
        );
    }

    public synchronized Map<String, Object> captcha() {
        String captchaId = id("captcha");
        String code = String.valueOf(1000 + random.nextInt(9000));
        captchas.put(captchaId, code);
        if (captchas.size() > 80) {
            captchas.remove(captchas.keySet().iterator().next());
        }
        return row(
                "captchaId", captchaId,
                "image", captchaSvg(code),
                "expiresInSeconds", 300
        );
    }

    public synchronized Map<String, Object> authOptions() {
        return row(
                "roles", List.of(
                        row("value", SUPER_ADMIN, "label", "超级管理员"),
                        row("value", GENERAL_MANAGER, "label", "总经理"),
                        row("value", WAR_DIRECTOR, "label", "战区总监"),
                        row("value", DEPARTMENT_MANAGER, "label", "部门经理"),
                        row("value", SALES_REP, "label", "销售代表"),
                        row("value", FINANCE_MANAGER, "label", "金融部经理"),
                        row("value", FINANCE_SPECIALIST, "label", "金融专员"),
                        row("value", ACCOUNTANT, "label", "会计")
                ),
                "departments", departments,
                "warZones", warZones
        );
    }

    public synchronized Map<String, Object> login(Map<String, Object> body) {
        validateCaptcha(body);
        String loginName = bodyText(body, "loginName", "");
        String password = bodyText(body, "password", "");
        if (loginName.isBlank() || password.isBlank()) {
            throw badRequest("账号和密码必填");
        }
        Map<String, Object> user = users.stream()
                .filter(item -> loginName.equalsIgnoreCase(text(item, "loginName")) || loginName.equalsIgnoreCase(text(item, "id")))
                .findFirst()
                .orElseThrow(() -> badRequest("账号或密码错误"));
        if (Boolean.FALSE.equals(user.get("enabled")) || "false".equalsIgnoreCase(text(user, "enabled"))) {
            throw badRequest("账号已停用");
        }
        if (!password.equals(text(user, "password"))) {
            throw badRequest("账号或密码错误");
        }
        String token = id("token");
        tokens.put(token, text(user, "id"));
        return row("token", token, "user", publicUser(user));
    }

    public synchronized Map<String, Object> register(Map<String, Object> body) {
        validateCaptcha(body);
        String loginName = bodyText(body, "loginName", "");
        String password = bodyText(body, "password", "");
        String name = bodyText(body, "name", "");
        String role = normalizeRole(bodyText(body, "role", SALES_REP));
        if (loginName.isBlank() || password.isBlank() || name.isBlank()) {
            throw badRequest("姓名、账号、密码必填");
        }
        if (users.stream().anyMatch(user -> loginName.equalsIgnoreCase(text(user, "loginName")))) {
            throw badRequest("登录账号已存在");
        }
        String departmentId = bodyText(body, "departmentId", "");
        String warZoneId = bodyText(body, "warZoneId", "");
        if (SALES_REP.equals(role) || DEPARTMENT_MANAGER.equals(role)) {
            Map<String, Object> department = department(departmentId).orElseThrow(() -> badRequest("销售代表和部门经理必须选择部门"));
            warZoneId = text(department, "warZoneId");
        }
        if (WAR_DIRECTOR.equals(role) && warZoneId.isBlank()) {
            throw badRequest("战区总监必须选择战区");
        }
        Map<String, Object> user = row(
                "id", id("u"),
                "loginName", loginName,
                "password", password,
                "name", name,
                "role", role,
                "roleName", roleName(role),
                "departmentId", departmentId,
                "warZoneId", warZoneId,
                "enabled", true,
                "createdAt", Instant.now().toString()
        );
        users.add(user);
        persist("REGISTER_USER", text(user, "id"), "crm_user", text(user, "id"), publicUser(user));
        return row("item", publicUser(user));
    }

    public synchronized Map<String, Object> customers(String actorId, String keyword, String status, int page, int size, String authorization) {
        Map<String, Object> currentActor = currentActor(authorization);
        Map<String, Object> actor = scopeActor(currentActor, actorId);
        String kw = safe(keyword).toLowerCase(Locale.ROOT);
        List<Map<String, Object>> items = customers.stream()
                .filter(customer -> visible(actor, customer))
                .filter(customer -> kw.isBlank() || contains(customer, kw))
                .filter(customer -> safe(status).isBlank() || status.equals(text(customer, "status")))
                .toList();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(500, Math.max(1, size));
        int fromIndex = Math.min(items.size(), (safePage - 1) * safeSize);
        int toIndex = Math.min(items.size(), fromIndex + safeSize);
        return row(
                "items", enrichCustomers(items.subList(fromIndex, toIndex)),
                "page", safePage,
                "size", safeSize,
                "total", items.size()
        );
    }

    public synchronized Map<String, Object> checkCustomer(String keyword, String authorization) {
        currentActor(authorization);
        String kw = normalizeDuplicateValue(keyword);
        if (kw.isBlank()) {
            throw badRequest("请输入手机号或身份证号");
        }
        List<Map<String, Object>> matches = customers.stream()
                .filter(customer -> duplicateMatches(customer, kw))
                .toList();
        return row("exists", !matches.isEmpty(), "matches", enrichCustomers(matches));
    }

    public synchronized Map<String, Object> createCustomer(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, SALES_REP);
        String name = bodyText(body, "name", "").trim();
        String phone = bodyText(body, "phone", "").trim();
        String ownerId = hasRole(actor, SUPER_ADMIN) ? bodyText(body, "ownerId", "") : text(actor, "id");
        if (name.isBlank() || phone.isBlank() || ownerId.isBlank()) {
            throw badRequest("客户姓名、电话、归属销售必填");
        }
        if (hasRole(actor, SALES_REP) && !ownerId.equals(text(actor, "id"))) {
            throw forbidden("销售代表只能为自己名下创建客户");
        }
        Map<String, Object> owner = user(ownerId).filter(user -> SALES_REP.equals(text(user, "role"))).orElseThrow(() -> badRequest("归属销售不存在"));
        String idNo = bodyText(body, "idNo", "").trim();
        Optional<Map<String, Object>> duplicate = customers.stream().filter(customer ->
                normalizeDuplicateValue(phone).equals(normalizeDuplicateValue(text(customer, "phone")))
                        || (!idNo.isBlank() && normalizeDuplicateValue(idNo).equals(normalizeDuplicateValue(text(customer, "idNo"))))
        ).findFirst();
        if (duplicate.isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "客户疑似已存在");
        }

        Map<String, Object> customer = row(
                "id", id("cust"),
                "type", bodyText(body, "type", "个人"),
                "name", name,
                "phone", phone,
                "idNo", idNo,
                "companyName", bodyText(body, "companyName", ""),
                "licenseNo", bodyText(body, "licenseNo", ""),
                "source", bodyText(body, "source", "电话开发"),
                "ownerId", ownerId,
                "departmentId", text(owner, "departmentId"),
                "warZoneId", text(owner, "warZoneId"),
                "status", "意向",
                "createdAt", Instant.now().toString(),
                "updatedAt", Instant.now().toString(),
                "lastContactAt", Instant.now().toString(),
                "poolReason", "",
                "comments", new ArrayList<Map<String, Object>>()
        );
        customers.add(customer);

        if (money(body.get("loanIntentAmount")).compareTo(BigDecimal.ZERO) > 0) {
            intentions.add(row("id", id("intent"), "customerId", text(customer, "id"), "amount", money(body.get("loanIntentAmount")).toPlainString(),
                    "purpose", bodyText(body, "loanPurpose", ""), "expectedDate", bodyText(body, "expectedDate", ""),
                    "probability", integer(body.get("probability"), 50), "status", "跟进中", "createdBy", ownerId, "createdAt", Instant.now().toString()));
        }
        persist("CREATE_CUSTOMER", text(actor, "id"), "customer", text(customer, "id"), customer);
        return enrichCustomer(customer);
    }

    public synchronized Map<String, Object> addNegotiation(String customerId, Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, SALES_REP);
        Map<String, Object> customer = customer(customerId);
        ensureSalesOwnerOrSuperAdmin(actor, customer);
        Map<String, Object> item = row("id", id("neg"), "customerId", customerId, "actorId", text(actor, "id"),
                "method", bodyText(body, "method", "电话"), "result", bodyText(body, "result", "有效沟通"),
                "summary", bodyText(body, "summary", ""), "nextAt", bodyText(body, "nextAt", ""), "at", Instant.now().toString());
        negotiations.add(item);
        touchContact(customer);
        persist("ADD_NEGOTIATION", text(actor, "id"), "customer_negotiation", text(item, "id"), item);
        return item;
    }

    public synchronized Map<String, Object> addIntention(String customerId, Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, SALES_REP);
        Map<String, Object> customer = customer(customerId);
        ensureSalesOwnerOrSuperAdmin(actor, customer);
        Map<String, Object> item = row("id", id("intent"), "customerId", customerId, "amount", money(body.get("amount")).toPlainString(),
                "purpose", bodyText(body, "purpose", ""), "expectedDate", bodyText(body, "expectedDate", ""),
                "probability", integer(body.get("probability"), 50), "status", bodyText(body, "status", "跟进中"),
                "createdBy", text(actor, "id"), "createdAt", Instant.now().toString());
        intentions.add(item);
        customer.put("status", "意向");
        touchContact(customer);
        persist("ADD_INTENTION", text(actor, "id"), "customer_intention", text(item, "id"), item);
        return item;
    }

    @SuppressWarnings("unchecked")
    public synchronized Map<String, Object> addNote(String customerId, Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, GENERAL_MANAGER, DEPARTMENT_MANAGER);
        Map<String, Object> customer = customer(customerId);
        ensureCustomerManageable(actor, customer);
        Map<String, Object> note = row("byUserId", text(actor, "id"), "content", bodyText(body, "content", ""), "at", Instant.now().toString());
        ((List<Map<String, Object>>) customer.computeIfAbsent("comments", key -> new ArrayList<Map<String, Object>>())).add(note);
        customer.put("updatedAt", Instant.now().toString());
        persist("ADD_CUSTOMER_NOTE", text(actor, "id"), "customer", customerId, note);
        return note;
    }

    public synchronized Map<String, Object> signContract(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, SALES_REP);
        Map<String, Object> customer = customer(bodyText(body, "customerId", ""));
        ensureSalesOwnerOrSuperAdmin(actor, customer);
        if (safe(customer.get("ownerId")).isBlank()) {
            throw badRequest("公海客户需先领取后才能签约");
        }
        BigDecimal amount = money(body.get("amount"));
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("合同金额必填");
        }
        String contractNo = bodyText(body, "contractNo", nextContractNo());
        if (contracts.stream().anyMatch(item -> contractNo.equalsIgnoreCase(text(item, "contractNo")))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "合同编号已存在，请更换编号或留空由系统生成");
        }
        Map<String, Object> contract = row("id", id("contract"), "contractNo", contractNo,
                "customerId", text(customer, "id"), "ownerId", text(customer, "ownerId"), "departmentId", text(customer, "departmentId"),
                "warZoneId", text(customer, "warZoneId"), "amount", amount.toPlainString(), "status", "已签约",
                "signedAt", Instant.now().toString(), "submittedAt", "", "attachments", normalizedUploadedAttachments(body.get("attachments")),
                "serviceFeeExpected", amount.multiply(money(params.get("serviceFeeRate"))).setScale(0, RoundingMode.HALF_UP).toPlainString(),
                "serviceFeeReceived", "0", "createdAt", Instant.now().toString(), "updatedAt", Instant.now().toString());
        contracts.add(contract);
        customer.put("status", "已签约");
        customer.put("updatedAt", Instant.now().toString());
        persist("SIGN_CONTRACT", text(actor, "id"), "contract", text(contract, "id"), contract);
        return enrichContract(contract);
    }

    @SuppressWarnings("unchecked")
    public synchronized List<Map<String, Object>> uploadContractAttachments(String contractId, List<MultipartFile> files, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, SALES_REP);
        Map<String, Object> contract = contract(contractId);
        ensureSalesContractOwnerOrSuperAdmin(actor, contract);
        if (files == null || files.isEmpty()) {
            throw badRequest("请选择要上传的合同文件");
        }
        List<Map<String, Object>> attachments = (List<Map<String, Object>>) contract.computeIfAbsent("attachments", key -> new ArrayList<Map<String, Object>>());
        List<Map<String, Object>> uploaded = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            if (file.getSize() > 10 * 1024 * 1024) {
                throw badRequest("单个合同文件不能超过 10MB");
            }
            try {
                String contentType = safe(file.getContentType()).isBlank() ? "application/octet-stream" : file.getContentType();
                String filename = safe(file.getOriginalFilename()).isBlank() ? "合同附件" : file.getOriginalFilename();
                String dataUrl = "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(file.getBytes());
                Map<String, Object> attachment = row(
                        "id", id("att"),
                        "name", filename,
                        "type", contentType,
                        "contentType", contentType,
                        "size", file.getSize(),
                        "dataUrl", dataUrl,
                        "uploadedBy", text(actor, "id"),
                        "uploadedAt", Instant.now().toString()
                );
                attachments.add(attachment);
                uploaded.add(attachment);
            } catch (IOException ex) {
                throw badRequest("合同文件读取失败");
            }
        }
        if (uploaded.isEmpty()) {
            throw badRequest("请选择有效的合同文件");
        }
        contract.put("updatedAt", Instant.now().toString());
        persist("UPLOAD_CONTRACT_ATTACHMENT", text(actor, "id"), "contract", contractId, uploaded);
        return uploaded;
    }

    public synchronized Map<String, Object> digitalCustomerChat(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        String question = bodyText(body, "question", "").trim();
        if (question.isBlank()) {
            throw badRequest("请输入要咨询的问题");
        }
        String answer = callQwen(question, actor);
        return row(
                "answer", answer,
                "voiceText", answer,
                "provider", "qwen",
                "model", safe(qwenModel).isBlank() ? "qwen-plus" : qwenModel,
                "configured", !safe(qwenApiKey).isBlank()
        );
    }

    public synchronized Map<String, Object> submitFinance(String contractId, Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, SALES_REP);
        Map<String, Object> contract = contract(contractId);
        ensureSalesContractOwnerOrSuperAdmin(actor, contract);
        String specialistId = bodyText(body, "specialistId", "");
        if (!specialistId.isBlank()) {
            user(specialistId)
                    .filter(user -> FINANCE_SPECIALIST.equals(text(user, "role")))
                    .orElseThrow(() -> badRequest("金融专员不存在"));
        }
        Map<String, Object> item = financeCases.stream()
                .filter(financeCase -> contractId.equals(text(financeCase, "contractId")))
                .findFirst()
                .orElseGet(() -> {
                    Map<String, Object> created = row("id", id("case"), "contractId", contractId, "customerId", text(contract, "customerId"),
                            "status", "待审核", "productId", bodyText(body, "productId", ""), "bankId", bodyText(body, "bankId", ""),
                            "specialistId", specialistId, "reviews", new ArrayList<Map<String, Object>>(),
                            "disbursement", null, "createdAt", Instant.now().toString(), "updatedAt", Instant.now().toString());
                    financeCases.add(created);
                    return created;
                });
        contract.put("status", "已提交金融");
        contract.put("submittedAt", Instant.now().toString());
        contract.put("updatedAt", Instant.now().toString());
        customer(text(contract, "customerId")).put("status", "金融审核");
        persist("SUBMIT_FINANCE", text(actor, "id"), "finance_case", text(item, "id"), item);
        return item;
    }

    @SuppressWarnings("unchecked")
    public synchronized Map<String, Object> audit(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, FINANCE_SPECIALIST);
        Map<String, Object> item = financeCase(bodyText(body, "caseId", ""));
        ensureFinanceCaseActionable(actor, item);
        String specialistId = hasRole(actor, FINANCE_SPECIALIST) ? text(actor, "id") : bodyText(body, "specialistId", text(item, "specialistId"));
        if (!specialistId.isBlank()) {
            user(specialistId)
                    .filter(user -> FINANCE_SPECIALIST.equals(text(user, "role")))
                    .orElseThrow(() -> badRequest("金融专员不存在"));
        }
        item.put("productId", bodyText(body, "productId", text(item, "productId")));
        item.put("bankId", bodyText(body, "bankId", text(item, "bankId")));
        item.put("specialistId", specialistId);
        String result = bodyText(body, "result", "通过");
        item.put("status", "拒绝".equals(result) ? "拒绝" : bodyText(body, "nextStatus", "银行审批"));
        ((List<Map<String, Object>>) item.computeIfAbsent("reviews", key -> new ArrayList<Map<String, Object>>()))
                .add(row("actorId", text(actor, "id"), "step", bodyText(body, "step", "金融审核"),
                        "result", result, "comment", bodyText(body, "comment", ""), "at", Instant.now().toString()));
        item.put("updatedAt", Instant.now().toString());
        contract(text(item, "contractId")).put("status", "拒绝".equals(result) ? "金融拒绝" : "审核中");
        persist("FINANCE_AUDIT", text(actor, "id"), "finance_case", text(item, "id"), item);
        return item;
    }

    public synchronized Map<String, Object> disbursement(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, FINANCE_SPECIALIST);
        Map<String, Object> item = financeCase(bodyText(body, "caseId", ""));
        ensureFinanceCaseActionable(actor, item);
        Map<String, Object> contract = contract(text(item, "contractId"));
        BigDecimal approvedAmount = money(body.get("approvedAmount"));
        if (approvedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("发放金额必填");
        }
        item.put("status", "已放款");
        item.put("disbursement", row("contractAmount", text(contract, "amount"), "approvedAmount", approvedAmount.toPlainString(),
                "bankRef", bodyText(body, "bankRef", ""), "releasedAt", Instant.now().toString()));
        item.put("updatedAt", Instant.now().toString());
        contract.put("status", "已放款");
        contract.put("updatedAt", Instant.now().toString());
        customer(text(contract, "customerId")).put("status", "已放款");
        persist("FINANCE_DISBURSEMENT", text(actor, "id"), "finance_case", text(item, "id"), item);
        return item;
    }

    public synchronized Map<String, Object> serviceFee(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, ACCOUNTANT);
        Map<String, Object> contract = contract(bodyText(body, "contractId", ""));
        ensureContractVisible(actor, contract);
        BigDecimal amount = money(body.get("amount"));
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("收费金额必填");
        }
        Map<String, Object> item = row("id", id("fee"), "contractId", text(contract, "id"), "customerId", text(contract, "customerId"),
                "phase", bodyText(body, "phase", "签约预收"), "amount", amount.toPlainString(), "method", bodyText(body, "method", "银行转账"),
                "accountantId", hasRole(actor, ACCOUNTANT) ? text(actor, "id") : bodyText(body, "accountantId", text(actor, "id")),
                "receivedAt", Instant.now().toString(), "remark", bodyText(body, "remark", ""));
        serviceFees.add(item);
        contract.put("serviceFeeReceived", serviceFees.stream()
                .filter(fee -> text(contract, "id").equals(text(fee, "contractId")))
                .map(fee -> money(fee.get("amount")))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .toPlainString());
        persist("COLLECT_SERVICE_FEE", text(actor, "id"), "service_fee", text(item, "id"), item);
        return item;
    }

    public synchronized Map<String, Object> workLog(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, SALES_REP);
        String repId = hasRole(actor, SUPER_ADMIN) ? bodyText(body, "repId", "") : text(actor, "id");
        if (hasRole(actor, SALES_REP) && !repId.equals(text(actor, "id"))) {
            throw forbidden("销售代表只能维护自己的工作日志");
        }
        user(repId).filter(user -> SALES_REP.equals(text(user, "role"))).orElseThrow(() -> badRequest("销售代表不存在"));
        String date = bodyText(body, "date", LocalDate.now().toString());
        Map<String, Object> item = workLogs.stream()
                .filter(log -> repId.equals(text(log, "repId")) && date.equals(text(log, "date")))
                .findFirst()
                .orElseGet(() -> {
                    Map<String, Object> created = row("id", id("log"), "repId", repId, "date", date, "createdAt", Instant.now().toString());
                    workLogs.add(created);
                    return created;
                });
        item.put("callCount", integer(body.get("callCount"), 0));
        item.put("validCallCount", integer(body.get("validCallCount"), 0));
        item.put("intentionCustomerCount", integer(body.get("intentionCustomerCount"), 0));
        item.put("meetingCustomerCount", integer(body.get("meetingCustomerCount"), 0));
        item.put("signedCustomerCount", integer(body.get("signedCustomerCount"), 0));
        item.put("note", bodyText(body, "note", ""));
        item.put("updatedAt", Instant.now().toString());
        persist("UPSERT_WORK_LOG", text(actor, "id"), "work_log", text(item, "id"), item);
        return item;
    }

    public synchronized Map<String, Object> transfer(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, GENERAL_MANAGER, DEPARTMENT_MANAGER);
        Map<String, Object> customer = customer(bodyText(body, "customerId", ""));
        ensureCustomerManageable(actor, customer);
        Map<String, Object> to = user(bodyText(body, "toOwnerId", ""))
                .filter(user -> SALES_REP.equals(text(user, "role")))
                .orElseThrow(() -> badRequest("目标销售代表不存在"));
        if (hasRole(actor, DEPARTMENT_MANAGER) && !text(actor, "departmentId").equals(text(to, "departmentId"))) {
            throw forbidden("部门经理只能在本部门销售之间迁移客户");
        }
        Object fromOwnerId = customer.get("ownerId");
        customer.put("ownerId", text(to, "id"));
        customer.put("departmentId", text(to, "departmentId"));
        customer.put("warZoneId", text(to, "warZoneId"));
        customer.put("status", "公海".equals(text(customer, "status")) ? "意向" : text(customer, "status"));
        customer.put("poolReason", "");
        customer.put("updatedAt", Instant.now().toString());
        transfers.add(row("id", id("transfer"), "customerId", text(customer, "id"), "fromOwnerId", fromOwnerId,
                "toOwnerId", text(to, "id"), "byUserId", text(actor, "id"), "reason", bodyText(body, "reason", "客户迁移"),
                "at", Instant.now().toString()));
        persist("TRANSFER_CUSTOMER", text(actor, "id"), "customer", text(customer, "id"), customer);
        return enrichCustomer(customer);
    }

    public synchronized Map<String, Object> moveToPool(String customerId, Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, GENERAL_MANAGER, DEPARTMENT_MANAGER);
        Map<String, Object> customer = customer(customerId);
        ensureCustomerManageable(actor, customer);
        if (Set.of("已签约", "金融审核", "已放款").contains(text(customer, "status"))) {
            throw badRequest("当前客户已进入合同或放款流程，不允许直接投入公海");
        }
        if ("公海".equals(text(customer, "status"))) {
            return enrichCustomer(customer);
        }

        Object fromOwnerId = customer.get("ownerId");
        customer.put("ownerId", null);
        customer.put("departmentId", null);
        customer.put("warZoneId", null);
        customer.put("status", "公海");
        customer.put("poolReason", bodyText(body, "reason", "手动投入公海"));
        customer.put("updatedAt", Instant.now().toString());

        transfers.add(row(
                "id", id("transfer"),
                "customerId", text(customer, "id"),
                "fromOwnerId", fromOwnerId,
                "toOwnerId", null,
                "byUserId", text(actor, "id"),
                "reason", text(customer, "poolReason"),
                "at", Instant.now().toString()
        ));
        persist("MOVE_CUSTOMER_TO_POOL", text(actor, "id"), "customer", text(customer, "id"), customer);
        return enrichCustomer(customer);
    }

    public synchronized List<Map<String, Object>> autoTransfer(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, GENERAL_MANAGER);
        int days = integer(body.get("days"), integer(params.get("unsignedPoolDays"), 7));
        Instant threshold = Instant.now().minus(Duration.ofDays(days));
        List<Map<String, Object>> moved = new ArrayList<>();
        for (Map<String, Object> customer : customers) {
            if (Set.of("已签约", "金融审核", "已放款", "公海").contains(text(customer, "status"))) {
                continue;
            }
            if (safe(customer.get("ownerId")).isBlank()) {
                continue;
            }
            Instant lastContact = parseInstant(text(customer, "lastContactAt"));
            if (lastContact.isBefore(threshold)) {
                Object fromOwnerId = customer.get("ownerId");
                customer.put("ownerId", null);
                customer.put("departmentId", null);
                customer.put("warZoneId", null);
                customer.put("status", "公海");
                customer.put("poolReason", "超过 " + days + " 天未签约");
                customer.put("updatedAt", Instant.now().toString());
                transfers.add(row("id", id("transfer"), "customerId", text(customer, "id"), "fromOwnerId", fromOwnerId,
                        "toOwnerId", null, "byUserId", text(actor, "id"), "reason", text(customer, "poolReason"),
                        "at", Instant.now().toString()));
                moved.add(enrichCustomer(customer));
            }
        }
        if (!moved.isEmpty()) {
            persist("AUTO_TRANSFER_TO_POOL", text(actor, "id"), "customer", "", row("days", days, "moved", moved));
        }
        return moved;
    }

    public synchronized Map<String, Object> claimPool(Map<String, Object> body, String authorization) {
        Map<String, Object> actor = currentActor(authorization);
        ensureAnyRole(actor, SUPER_ADMIN, SALES_REP);
        Map<String, Object> customer = customer(bodyText(body, "customerId", ""));
        if (!"公海".equals(text(customer, "status"))) {
            throw badRequest("只有公海客户可以领取");
        }
        String repId = hasRole(actor, SUPER_ADMIN) ? bodyText(body, "repId", "") : text(actor, "id");
        if (hasRole(actor, SALES_REP) && !repId.equals(text(actor, "id"))) {
            throw forbidden("销售代表只能领取到自己名下");
        }
        Map<String, Object> rep = user(repId)
                .filter(user -> SALES_REP.equals(text(user, "role")))
                .orElseThrow(() -> badRequest("领取人必须是销售代表"));
        customer.put("ownerId", text(rep, "id"));
        customer.put("departmentId", text(rep, "departmentId"));
        customer.put("warZoneId", text(rep, "warZoneId"));
        customer.put("status", "意向");
        customer.put("poolReason", "");
        touchContact(customer);
        transfers.add(row("id", id("transfer"), "customerId", text(customer, "id"), "fromOwnerId", null,
                "toOwnerId", text(rep, "id"), "byUserId", text(rep, "id"), "reason", "公海领取", "at", Instant.now().toString()));
        persist("CLAIM_POOL_CUSTOMER", text(actor, "id"), "customer", text(customer, "id"), customer);
        return enrichCustomer(customer);
    }

    private boolean loadSnapshot() {
        if (repository.hasBusinessData()) {
            loadSnapshot(repository.loadSnapshot());
            return true;
        }
        Optional<Map<String, Object>> legacySnapshot = repository.loadLegacySnapshot();
        legacySnapshot.ifPresent(this::loadSnapshot);
        return legacySnapshot.isPresent();
    }

    private void persist() {
        repository.saveSnapshot(snapshot());
    }

    private void persist(String action, String actorId, String entityType, String entityId, Object detail) {
        persist();
        try {
            repository.audit(action, actorId, entityType, entityId, detail);
        } catch (RuntimeException ex) {
            log.warn("Failed to write audit log for {} {} {}", action, entityType, entityId, ex);
        }
    }

    private void loadSnapshot(Map<String, Object> snapshot) {
        loadMap("params", params, snapshot);
        loadList("warZones", warZones, snapshot);
        loadList("departments", departments, snapshot);
        loadList("users", users, snapshot);
        loadList("products", products, snapshot);
        loadList("banks", banks, snapshot);
        loadList("customers", customers, snapshot);
        loadList("intentions", intentions, snapshot);
        loadList("negotiations", negotiations, snapshot);
        loadList("contracts", contracts, snapshot);
        loadList("financeCases", financeCases, snapshot);
        loadList("serviceFees", serviceFees, snapshot);
        loadList("workLogs", workLogs, snapshot);
        loadList("transfers", transfers, snapshot);
    }

    private Map<String, Object> snapshot() {
        return row(
                "params", params,
                "warZones", warZones,
                "departments", departments,
                "users", users,
                "products", products,
                "banks", banks,
                "customers", customers,
                "intentions", intentions,
                "negotiations", negotiations,
                "contracts", contracts,
                "financeCases", financeCases,
                "serviceFees", serviceFees,
                "workLogs", workLogs,
                "transfers", transfers
        );
    }

    @SuppressWarnings("unchecked")
    private void loadMap(String key, Map<String, Object> target, Map<String, Object> snapshot) {
        Object value = snapshot.get(key);
        if (!(value instanceof Map<?, ?> map)) {
            return;
        }
        target.clear();
        target.putAll((Map<String, Object>) map);
    }

    @SuppressWarnings("unchecked")
    private void loadList(String key, List<Map<String, Object>> target, Map<String, Object> snapshot) {
        Object value = snapshot.get(key);
        if (!(value instanceof List<?> list)) {
            return;
        }
        target.clear();
        for (Object item : list) {
            if (item instanceof Map<?, ?> map) {
                target.add(new LinkedHashMap<>((Map<String, Object>) map));
            }
        }
    }

    public synchronized List<Map<String, Object>> performance(String actorId, String authorization) {
        Map<String, Object> currentActor = currentActor(authorization);
        Map<String, Object> actor = scopeActor(currentActor, actorId);
        return performanceRows(actor);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> normalizedUploadedAttachments(Object rawAttachments) {
        List<Map<String, Object>> normalized = new ArrayList<>();
        if (!(rawAttachments instanceof List<?> list)) {
            return normalized;
        }
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> map)) {
                continue;
            }
            Map<String, Object> attachment = new LinkedHashMap<>((Map<String, Object>) map);
            if (safe(attachment.get("dataUrl")).isBlank() && safe(attachment.get("url")).startsWith("data:")) {
                attachment.put("dataUrl", attachment.get("url"));
            }
            if (!safe(attachment.get("dataUrl")).isBlank()) {
                attachment.putIfAbsent("id", id("att"));
                attachment.putIfAbsent("name", "合同附件");
                attachment.putIfAbsent("uploadedAt", Instant.now().toString());
                normalized.add(attachment);
            }
        }
        return normalized;
    }

    private String callQwen(String question, Map<String, Object> actor) {
        String apiKey = safe(qwenApiKey).trim();
        if (apiKey.isBlank()) {
            return "当前还没有配置千问 API Key。请在后端环境变量中设置 DASHSCOPE_API_KEY，配置完成后我就可以通过千问模型回答业务问题。你刚才的问题是：" + question;
        }
        String configuredBaseUrl = safe(qwenBaseUrl).trim();
        String baseUrl = configuredBaseUrl.isBlank() ? "https://dashscope.aliyuncs.com/compatible-mode/v1" : configuredBaseUrl.replaceAll("/+$", "");
        String configuredModel = safe(qwenModel).trim();
        String model = configuredModel.isBlank() ? "qwen-plus" : configuredModel;
        boolean codingPlanEndpoint = isCodingPlanEndpoint(baseUrl);
        boolean codingPlanKey = apiKey.regionMatches(true, 0, "sk-sp-", 0, 6);
        if (codingPlanKey && !codingPlanEndpoint) {
            log.warn("Qwen API key appears to be a Coding Plan key. host={}, model={}", qwenBaseHost(baseUrl), model);
            return "当前配置的是 Coding Plan 专属 API Key（sk-sp- 开头），不能用于百炼 Model Studio 的 DashScope 兼容接口。请在百炼 Model Studio 的 API Key 页面创建通用 API Key（通常是 sk- 开头、不是 sk-sp-），并确认 Base URL 与该 Key 所属地域一致。";
        }
        if (codingPlanEndpoint && !codingPlanKey) {
            log.warn("Qwen base URL appears to be a Coding Plan endpoint but the API key is not sk-sp. host={}, model={}", qwenBaseHost(baseUrl), model);
            return "当前 Base URL 是 Coding Plan 专属接口，需要使用 sk-sp- 开头的 Coding Plan 专属 API Key。";
        }
        Map<String, Object> payload = row(
                "model", model,
                "temperature", 0.4,
                "messages", List.of(
                        row("role", "system", "content", "你是大富翁金融服务贷款业务管理系统的数字客户助手。请用简洁、稳妥、业务化的中文回答客户管理、合同、金融进件、服务费、公海规则、移动端使用等问题；涉及合规和风控时提醒用户以公司制度和真实材料为准。"),
                        row("role", "user", "content", "当前登录用户：" + text(actor, "name") + "，角色：" + roleName(text(actor, "role")) + "。问题：" + question)
                )
        );
        try {
            Map<String, Object> response = RestClient.builder()
                    .baseUrl(baseUrl)
                    .defaultHeader("Authorization", "Bearer " + apiKey)
                    .build()
                    .post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
            });
            String answer = extractQwenAnswer(response);
            return answer.isBlank() ? "千问接口已返回，但没有解析到有效回答，请稍后再试。" : answer;
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            String responseBody = ex.getResponseBodyAsString();
            log.warn("Qwen call failed with HTTP {}. host={}, model={}, body={}",
                    status, qwenBaseHost(baseUrl), model, abbreviate(responseBody, 500));
            return qwenHttpErrorMessage(status, model, baseUrl, responseBody);
        } catch (ResourceAccessException ex) {
            log.warn("Qwen call failed due to network access. host={}, model={}, message={}",
                    qwenBaseHost(baseUrl), model, ex.getMessage());
            return "千问网络连接失败。请确认后端机器可以访问 DashScope Base URL，并检查代理、防火墙或证书配置。";
        } catch (RuntimeException ex) {
            log.warn("Qwen call failed unexpectedly. host={}, model={}, message={}",
                    qwenBaseHost(baseUrl), model, ex.getMessage());
            return "千问接口暂时不可用，请检查 DASHSCOPE_API_KEY、网络和模型配置。你可以稍后重试，或先查看系统内的业务数据。";
        }
    }

    private String qwenHttpErrorMessage(int status, String model, String baseUrl, String responseBody) {
        boolean codingPlanEndpoint = isCodingPlanEndpoint(baseUrl);
        String body = safe(responseBody).toLowerCase(Locale.ROOT);
        if (status == 401 || status == 403) {
            if (body.contains("allocationquota.freetieronly") || body.contains("free tier of the model has been exhausted")) {
                return "当前模型 " + model + " 的免费额度已用完（HTTP 403：AllocationQuota.FreeTierOnly）。请在百炼控制台关闭“仅使用免费额度”以启用付费调用，或把 DASHSCOPE_MODEL 改为仍有可用额度的模型，例如 qwen3.5-plus 或 qwen-plus。";
            }
            if (body.contains("invalid_api_key") || body.contains("incorrect api key")) {
                return "千问 API Key 无效（HTTP " + status + "）。请确认 DASHSCOPE_API_KEY 属于当前 Base URL 对应地域，且没有复制错或被删除。";
            }
            if (codingPlanEndpoint) {
                return "Coding Plan 接口鉴权失败（HTTP " + status + "）。请确认 DASHSCOPE_API_KEY 是 sk-sp- 开头的 Coding Plan 专属 API Key，并且该 Key 未被删除或禁用。";
            }
            return "千问鉴权失败（HTTP " + status + "）。请使用百炼 Model Studio 通用 API Key（通常是 sk- 开头、不是 Coding Plan 专属 sk-sp-），并确认 Base URL 与 API Key 所属地域一致。";
        }
        if (status == 400 || status == 404) {
            return "千问请求参数或模型配置异常（HTTP " + status + "）。当前模型：" + model + "。请确认该模型在当前地域可用，例如 qwen-plus 或 qwen3.5-plus。";
        }
        if (status == 429) {
            if (body.contains("insufficient_quota") || body.contains("quota exceeded")) {
                if (codingPlanEndpoint) {
                    return "Coding Plan 月度配额已用完（HTTP 429：month allocated quota exceeded）。请在阿里云控制台检查套餐额度，等待额度刷新，或更换有可用额度的 API Key。";
                }
                return "千问调用额度不足（HTTP 429）。请在百炼控制台检查额度，或更换有可用额度的 API Key。";
            }
            return "千问调用触发限流或额度不足（HTTP 429）。请稍后重试，或检查百炼控制台额度与限流配置。";
        }
        if (status >= 500) {
            return "千问服务端暂时不可用（HTTP " + status + "）。请稍后重试。";
        }
        return "千问接口返回异常（HTTP " + status + "）。请检查 DASHSCOPE_API_KEY、Base URL 和模型配置。";
    }

    private boolean isCodingPlanEndpoint(String baseUrl) {
        return "coding.dashscope.aliyuncs.com".equalsIgnoreCase(qwenBaseHost(baseUrl));
    }

    private String qwenBaseHost(String baseUrl) {
        try {
            return safe(URI.create(baseUrl).getHost());
        } catch (IllegalArgumentException ex) {
            return baseUrl;
        }
    }

    private static String abbreviate(String value, int maxLength) {
        String text = safe(value).replaceAll("\\s+", " ").trim();
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
    }

    private String extractQwenAnswer(Map<String, Object> response) {
        if (response == null || !(response.get("choices") instanceof List<?> choices) || choices.isEmpty()) {
            return "";
        }
        Object first = choices.get(0);
        if (!(first instanceof Map<?, ?> choice)) {
            return "";
        }
        Object message = choice.get("message");
        if (message instanceof Map<?, ?> messageMap) {
            return safe(messageMap.get("content"));
        }
        return safe(choice.get("text"));
    }

    private List<Map<String, Object>> performanceRows(Map<String, Object> actor) {
        return users.stream()
                .filter(user -> SALES_REP.equals(text(user, "role")))
                .filter(rep -> visibleRep(actor, rep))
                .map(this::repPerformance)
                .sorted(Comparator.comparing((Map<String, Object> row) -> money(row.get("disbursedAmount"))).reversed())
                .toList();
    }

    private Map<String, Object> dashboard(Map<String, Object> actor) {
        List<Map<String, Object>> visibleCustomers = customers.stream().filter(customer -> visible(actor, customer)).toList();
        List<Map<String, Object>> activeCustomers = visibleCustomers.stream().filter(customer -> !"公海".equals(text(customer, "status"))).toList();
        Set<String> customerIds = visibleCustomers.stream().map(customer -> text(customer, "id")).collect(Collectors.toSet());
        List<Map<String, Object>> scopedContracts = contracts.stream().filter(contract -> customerIds.contains(text(contract, "customerId"))).toList();
        List<Map<String, Object>> scopedCases = financeCases.stream().filter(item -> customerIds.contains(text(item, "customerId"))).toList();
        List<Map<String, Object>> scopedFees = serviceFees.stream().filter(fee -> customerIds.contains(text(fee, "customerId"))).toList();
        BigDecimal disbursedAmount = scopedCases.stream().map(item -> disbursedAmount(item)).reduce(BigDecimal.ZERO, BigDecimal::add);
        return row(
                "customerCount", visibleCustomers.size(),
                "activeCustomerCount", activeCustomers.size(),
                "intentionCount", visibleCustomers.stream().filter(customer -> "意向".equals(text(customer, "status"))).count(),
                "signedContractCount", scopedContracts.size(),
                "contractAmount", sum(scopedContracts, "amount").toPlainString(),
                "disbursedAmount", disbursedAmount.toPlainString(),
                "serviceFeeReceived", sum(scopedFees, "amount").toPlainString(),
                "publicPoolCount", customers.stream().filter(customer -> "公海".equals(text(customer, "status"))).count(),
                "pendingFinanceCount", scopedCases.stream().filter(item -> !"已放款".equals(text(item, "status")) && !"拒绝".equals(text(item, "status"))).count()
        );
    }

    private Map<String, Object> repPerformance(Map<String, Object> rep) {
        String repId = text(rep, "id");
        List<Map<String, Object>> repContracts = contracts.stream().filter(contract -> repId.equals(text(contract, "ownerId"))).toList();
        Set<String> contractIds = repContracts.stream().map(contract -> text(contract, "id")).collect(Collectors.toSet());
        List<Map<String, Object>> repCases = financeCases.stream().filter(item -> contractIds.contains(text(item, "contractId"))).toList();
        List<Map<String, Object>> repLogs = workLogs.stream().filter(log -> repId.equals(text(log, "repId"))).toList();
        BigDecimal disbursedAmount = repCases.stream().map(this::disbursedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return row(
                "repId", repId,
                "repName", text(rep, "name"),
                "departmentName", departmentName(text(rep, "departmentId")),
                "warZoneName", warZoneName(text(rep, "warZoneId")),
                "customerCount", customers.stream().filter(customer -> repId.equals(text(customer, "ownerId"))).count(),
                "signedContractCount", repContracts.size(),
                "contractAmount", sum(repContracts, "amount").toPlainString(),
                "disbursedAmount", disbursedAmount.toPlainString(),
                "serviceFeeReceived", serviceFees.stream()
                        .filter(fee -> contractIds.contains(text(fee, "contractId")))
                        .map(fee -> money(fee.get("amount")))
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .toPlainString(),
                "callCount", repLogs.stream().mapToInt(log -> integer(log.get("callCount"), 0)).sum(),
                "validCallCount", repLogs.stream().mapToInt(log -> integer(log.get("validCallCount"), 0)).sum(),
                "intentionCustomerCount", repLogs.stream().mapToInt(log -> integer(log.get("intentionCustomerCount"), 0)).sum(),
                "meetingCustomerCount", repLogs.stream().mapToInt(log -> integer(log.get("meetingCustomerCount"), 0)).sum(),
                "commission", disbursedAmount.multiply(money(params.get("commissionRate"))).setScale(0, RoundingMode.HALF_UP).toPlainString()
        );
    }

    private Map<String, Object> currentActor(String authorization) {
        String token = parseBearerToken(authorization);
        if (token.isBlank()) {
            throw unauthorized("请先登录系统");
        }
        String actorId = tokens.get(token);
        if (actorId == null) {
            throw unauthorized("登录已失效，请重新登录");
        }
        Map<String, Object> actor = user(actorId).orElseThrow(() -> unauthorized("当前账号不存在"));
        if (Boolean.FALSE.equals(actor.get("enabled")) || "false".equalsIgnoreCase(text(actor, "enabled"))) {
            throw forbidden("当前账号已停用");
        }
        return actor;
    }

    private Map<String, Object> scopeActor(Map<String, Object> currentActor, String requestedActorId) {
        if (safe(requestedActorId).isBlank() || requestedActorId.equals(text(currentActor, "id"))) {
            return currentActor;
        }
        if (!hasRole(currentActor, SUPER_ADMIN)) {
            throw forbidden("当前账号不能切换数据视角");
        }
        return actor(requestedActorId);
    }

    private boolean hasRole(Map<String, Object> actor, String... roles) {
        String role = normalizeRole(text(actor, "role"));
        return Set.of(roles).contains(role);
    }

    private void ensureAnyRole(Map<String, Object> actor, String... roles) {
        if (!hasRole(actor, roles)) {
            throw forbidden("当前角色无权执行此操作");
        }
    }

    private void ensureCustomerVisible(Map<String, Object> actor, Map<String, Object> customer) {
        if (!visible(actor, customer)) {
            throw forbidden("当前账号无权查看该客户");
        }
    }

    private void ensureContractVisible(Map<String, Object> actor, Map<String, Object> contract) {
        if (!visibleContract(actor, contract)) {
            throw forbidden("当前账号无权查看该合同");
        }
    }

    private void ensureSalesOwnerOrSuperAdmin(Map<String, Object> actor, Map<String, Object> customer) {
        ensureCustomerVisible(actor, customer);
        if (!hasRole(actor, SUPER_ADMIN) && !text(actor, "id").equals(text(customer, "ownerId"))) {
            throw forbidden("只有客户归属销售可以继续跟进或签约");
        }
    }

    private void ensureSalesContractOwnerOrSuperAdmin(Map<String, Object> actor, Map<String, Object> contract) {
        ensureContractVisible(actor, contract);
        if (!hasRole(actor, SUPER_ADMIN) && !text(actor, "id").equals(text(contract, "ownerId"))) {
            throw forbidden("只有合同归属销售可以提交金融审核");
        }
    }

    private void ensureCustomerManageable(Map<String, Object> actor, Map<String, Object> customer) {
        ensureCustomerVisible(actor, customer);
        if (hasRole(actor, SUPER_ADMIN, GENERAL_MANAGER)) {
            return;
        }
        if (hasRole(actor, DEPARTMENT_MANAGER)
                && !"公海".equals(text(customer, "status"))
                && text(actor, "departmentId").equals(text(customer, "departmentId"))) {
            return;
        }
        throw forbidden("当前角色不能管理该客户");
    }

    private void ensureFinanceCaseActionable(Map<String, Object> actor, Map<String, Object> item) {
        if (hasRole(actor, SUPER_ADMIN)) {
            return;
        }
        if (!visibleFinanceCase(actor, item)) {
            throw forbidden("当前账号无权处理该金融进件");
        }
        String specialistId = text(item, "specialistId");
        if (!specialistId.isBlank() && !specialistId.equals(text(actor, "id"))) {
            throw forbidden("当前金融专员未被分配处理该进件");
        }
    }

    private boolean visibleContract(Map<String, Object> actor, Map<String, Object> contract) {
        return customerOptional(text(contract, "customerId"))
                .map(customer -> visible(actor, customer))
                .orElse(false);
    }

    private boolean visibleFinanceCase(Map<String, Object> actor, Map<String, Object> item) {
        return contracts.stream()
                .filter(contract -> text(item, "contractId").equals(text(contract, "id")))
                .findFirst()
                .map(contract -> visibleContract(actor, contract))
                .orElse(false);
    }

    private boolean visible(Map<String, Object> actor, Map<String, Object> customer) {
        String role = text(actor, "role");
        if (Set.of(SUPER_ADMIN, ADMIN, GENERAL_MANAGER, FINANCE_MANAGER, FINANCE_SPECIALIST, ACCOUNTANT).contains(role)) {
            return true;
        }
        if ("公海".equals(text(customer, "status"))) {
            return true;
        }
        if (WAR_DIRECTOR.equals(role)) {
            return text(actor, "warZoneId").equals(text(customer, "warZoneId"));
        }
        if (DEPARTMENT_MANAGER.equals(role)) {
            return text(actor, "departmentId").equals(text(customer, "departmentId"));
        }
        if (SALES_REP.equals(role)) {
            return text(actor, "id").equals(text(customer, "ownerId"));
        }
        return false;
    }

    private boolean visibleRep(Map<String, Object> actor, Map<String, Object> rep) {
        String role = text(actor, "role");
        if (Set.of(SUPER_ADMIN, ADMIN, GENERAL_MANAGER, FINANCE_MANAGER, FINANCE_SPECIALIST, ACCOUNTANT).contains(role)) {
            return true;
        }
        if (WAR_DIRECTOR.equals(role)) {
            return text(actor, "warZoneId").equals(text(rep, "warZoneId"));
        }
        if (DEPARTMENT_MANAGER.equals(role)) {
            return text(actor, "departmentId").equals(text(rep, "departmentId"));
        }
        if (SALES_REP.equals(role)) {
            return text(actor, "id").equals(text(rep, "id"));
        }
        return false;
    }

    private boolean contains(Map<String, Object> customer, String keyword) {
        return List.of("name", "phone", "idNo", "companyName", "licenseNo").stream()
                .map(customer::get)
                .filter(Objects::nonNull)
                .map(value -> value.toString().toLowerCase(Locale.ROOT))
                .anyMatch(value -> value.contains(keyword));
    }

    private boolean duplicateMatches(Map<String, Object> customer, String keyword) {
        return normalizeDuplicateValue(text(customer, "phone")).equals(keyword)
                || normalizeDuplicateValue(text(customer, "idNo")).equals(keyword);
    }

    private String normalizeDuplicateValue(Object value) {
        return safe(value).trim().replace(" ", "").toLowerCase(Locale.ROOT);
    }

    private List<Map<String, Object>> enrichCustomers(List<Map<String, Object>> items) {
        return items.stream().map(this::enrichCustomer).toList();
    }

    private List<Map<String, Object>> enrichContracts(List<Map<String, Object>> items) {
        return items.stream().map(this::enrichContract).toList();
    }

    private Map<String, Object> enrichCustomer(Map<String, Object> customer) {
        Map<String, Object> item = new LinkedHashMap<>(customer);
        item.put("ownerName", user(text(customer, "ownerId")).map(user -> text(user, "name")).orElse("公海"));
        item.put("departmentName", departmentName(text(customer, "departmentId")));
        item.put("warZoneName", warZoneName(text(customer, "warZoneId")));
        return item;
    }

    private Map<String, Object> enrichContract(Map<String, Object> contract) {
        Map<String, Object> item = new LinkedHashMap<>(contract);
        customerOptional(text(contract, "customerId")).ifPresent(customer -> {
            item.put("customerName", text(customer, "name"));
            item.put("customerPhone", text(customer, "phone"));
            item.put("customerType", text(customer, "type"));
            item.put("customerIdNo", text(customer, "idNo"));
            item.put("companyName", text(customer, "companyName"));
            item.put("licenseNo", text(customer, "licenseNo"));
        });
        item.put("ownerName", user(text(contract, "ownerId")).map(user -> text(user, "name")).orElse(""));
        item.put("departmentName", departmentName(text(contract, "departmentId")));
        item.put("warZoneName", warZoneName(text(contract, "warZoneId")));
        return item;
    }

    private List<Map<String, Object>> publicUsers() {
        return users.stream().map(this::publicUser).toList();
    }

    private Map<String, Object> publicUser(Map<String, Object> user) {
        Map<String, Object> item = new LinkedHashMap<>(user);
        item.remove("password");
        item.put("roleName", roleName(text(user, "role")));
        item.put("departmentName", departmentName(text(user, "departmentId")));
        item.put("warZoneName", warZoneName(text(user, "warZoneId")));
        return item;
    }

    private Map<String, Object> actor(String actorId) {
        return user(actorId).orElseThrow(() -> notFound("用户不存在"));
    }

    private Map<String, Object> customer(String customerId) {
        return customerOptional(customerId).orElseThrow(() -> notFound("客户不存在"));
    }

    private Optional<Map<String, Object>> customerOptional(String customerId) {
        return customers.stream().filter(customer -> customerId.equals(text(customer, "id"))).findFirst();
    }

    private Map<String, Object> contract(String contractId) {
        return contracts.stream().filter(contract -> contractId.equals(text(contract, "id"))).findFirst().orElseThrow(() -> notFound("合同不存在"));
    }

    private Map<String, Object> financeCase(String caseId) {
        return financeCases.stream().filter(item -> caseId.equals(text(item, "id"))).findFirst().orElseThrow(() -> notFound("金融审核单不存在"));
    }

    private Optional<Map<String, Object>> user(String userId) {
        return users.stream().filter(user -> userId != null && userId.equals(text(user, "id"))).findFirst();
    }

    private Optional<Map<String, Object>> department(String departmentId) {
        return departments.stream().filter(department -> departmentId != null && departmentId.equals(text(department, "id"))).findFirst();
    }

    private String departmentName(String departmentId) {
        return departments.stream().filter(department -> departmentId.equals(text(department, "id"))).map(department -> text(department, "name")).findFirst().orElse("");
    }

    private String warZoneName(String warZoneId) {
        return warZones.stream().filter(warZone -> warZoneId.equals(text(warZone, "id"))).map(warZone -> text(warZone, "name")).findFirst().orElse("");
    }

    private BigDecimal disbursedAmount(Map<String, Object> financeCase) {
        Object disbursement = financeCase.get("disbursement");
        if (!(disbursement instanceof Map<?, ?> map)) {
            return BigDecimal.ZERO;
        }
        return money(map.get("approvedAmount"));
    }

    private BigDecimal sum(List<Map<String, Object>> items, String field) {
        return items.stream().map(item -> money(item.get(field))).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void ensureDataDefaults() {
        params.putIfAbsent("unsignedPoolDays", 7);
        params.putIfAbsent("serviceFeeRate", "0.03");
        params.putIfAbsent("commissionRate", "0.025");
        ensureLoginDefaults();
        ensureBankDefaults();
        normalizeContractAttachments();
    }

    private void ensureBankDefaults() {
        addBankIfMissing("bank-icbc", "中国工商银行");
        addBankIfMissing("bank-abc", "中国农业银行");
        addBankIfMissing("bank-boc", "中国银行");
        addBankIfMissing("bank-ccb", "中国建设银行");
        addBankIfMissing("bank-comm", "交通银行");
        addBankIfMissing("bank-psbc", "中国邮政储蓄银行");
        addBankIfMissing("bank-cmb", "招商银行");
        addBankIfMissing("bank-spdb", "浦发银行");
        addBankIfMissing("bank-cib", "兴业银行");
        addBankIfMissing("bank-citic", "中信银行");
        addBankIfMissing("bank-cmbc", "中国民生银行");
        addBankIfMissing("bank-pab", "平安银行");
        addBankIfMissing("bank-czbank", "浙商银行");
        addBankIfMissing("bank-hz", "杭州联合银行");
        addBankIfMissing("bank-nb", "宁波商业银行");
        addBankIfMissing("bank-other", "其他银行");
    }

    private void addBankIfMissing(String id, String name) {
        boolean exists = banks.stream().anyMatch(bank -> id.equals(text(bank, "id")) || name.equals(text(bank, "name")));
        if (!exists) {
            banks.add(row("id", id, "name", name));
        }
    }

    private void normalizeContractAttachments() {
        for (Map<String, Object> contract : contracts) {
            contract.put("attachments", normalizedUploadedAttachments(contract.get("attachments")));
        }
    }

    private void ensureLoginDefaults() {
        Map<String, String> loginNames = rowText(
                "u-admin", "admin",
                "u-gm", "gm",
                "u-director-east", "director1",
                "u-director-west", "director2",
                "u-finance-manager", "finance_manager",
                "u-finance-1", "finance1",
                "u-finance-2", "finance2",
                "u-accountant", "accountant"
        );
        for (Map<String, Object> user : users) {
            String userId = text(user, "id");
            if ("u-admin".equals(userId) && ADMIN.equals(text(user, "role"))) {
                user.put("role", SUPER_ADMIN);
            }
            user.putIfAbsent("loginName", loginNames.getOrDefault(userId, userId.replace("u-", "")));
            user.putIfAbsent("password", "123456");
            user.putIfAbsent("enabled", true);
            user.put("roleName", roleName(text(user, "role")));
        }
    }

    private String normalizeRole(String role) {
        if (ADMIN.equals(role)) {
            return SUPER_ADMIN;
        }
        if (Set.of(SUPER_ADMIN, GENERAL_MANAGER, WAR_DIRECTOR, DEPARTMENT_MANAGER, SALES_REP, FINANCE_MANAGER, FINANCE_SPECIALIST, ACCOUNTANT).contains(role)) {
            return role;
        }
        return SALES_REP;
    }

    private String roleName(String role) {
        return switch (role) {
            case SUPER_ADMIN, ADMIN -> "超级管理员";
            case GENERAL_MANAGER -> "总经理";
            case WAR_DIRECTOR -> "战区总监";
            case DEPARTMENT_MANAGER -> "部门经理";
            case SALES_REP -> "销售代表";
            case FINANCE_MANAGER -> "金融部经理";
            case FINANCE_SPECIALIST -> "金融专员";
            case ACCOUNTANT -> "会计";
            default -> "业务用户";
        };
    }

    private void validateCaptcha(Map<String, Object> body) {
        String captchaId = bodyText(body, "captchaId", "");
        String captchaCode = bodyText(body, "captchaCode", "");
        String expected = captchas.remove(captchaId);
        if (expected == null || !expected.equalsIgnoreCase(captchaCode)) {
            throw badRequest("验证码错误或已过期");
        }
    }

    private String captchaSvg(String code) {
        StringBuilder circles = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            circles.append("<circle cx=\"").append(10 + random.nextInt(120)).append("\" cy=\"")
                    .append(8 + random.nextInt(32)).append("\" r=\"")
                    .append(1 + random.nextInt(3)).append("\" fill=\"#d8dee8\"/>");
        }
        return """
                <svg xmlns="http://www.w3.org/2000/svg" width="150" height="48" viewBox="0 0 150 48">
                  <rect width="150" height="48" rx="8" fill="#eef5f7"/>
                  <path d="M8 35 C42 12, 70 42, 142 16" fill="none" stroke="#176b87" stroke-width="2" opacity=".35"/>
                  %s
                  <text x="50%%" y="55%%" dominant-baseline="middle" text-anchor="middle"
                        font-size="24" font-family="Consolas, Arial" font-weight="700"
                        fill="#123744" letter-spacing="6">%s</text>
                </svg>
                """.formatted(circles, code);
    }

    private void touchContact(Map<String, Object> customer) {
        customer.put("lastContactAt", Instant.now().toString());
        customer.put("updatedAt", Instant.now().toString());
    }

    private static Map<String, Object> row(Object... values) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            row.put(String.valueOf(values[i]), values[i + 1]);
        }
        return row;
    }

    private static Map<String, String> rowText(String... values) {
        Map<String, String> row = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            row.put(values[i], values[i + 1]);
        }
        return row;
    }

    private static String id(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String nextContractNo() {
        String prefix = "DFW-" + LocalDate.now().toString().replace("-", "") + "-";
        int maxSequence = contracts.stream()
                .map(contract -> text(contract, "contractNo"))
                .filter(contractNo -> contractNo.startsWith(prefix))
                .map(contractNo -> contractNo.substring(prefix.length()))
                .mapToInt(value -> integer(value, 0))
                .max()
                .orElse(0);
        return prefix + String.format("%03d", maxSequence + 1);
    }

    private static String daysAgo(long days) {
        return Instant.now().minus(Duration.ofDays(days)).toString();
    }

    private static String text(Map<String, Object> row, String key) {
        return safe(row.get(key));
    }

    private static String safe(Object value) {
        return value == null ? "" : value.toString();
    }

    private static String parseBearerToken(String authorization) {
        String value = safe(authorization).trim();
        if (value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return value.substring(7).trim();
        }
        return value;
    }

    private static String bodyText(Map<String, Object> body, String key, String fallback) {
        String value = safe(body.get(key));
        return value.isBlank() ? fallback : value;
    }

    private static int integer(Object value, int fallback) {
        if (value == null || value.toString().isBlank()) {
            return fallback;
        }
        try {
            return new BigDecimal(value.toString()).intValue();
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static BigDecimal money(Object value) {
        if (value == null || value.toString().isBlank()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(value.toString());
    }

    private static Instant parseInstant(String value) {
        try {
            return Instant.parse(value);
        } catch (RuntimeException ex) {
            return Instant.now();
        }
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException unauthorized(String message) {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, message);
    }

    private static ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, message);
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
