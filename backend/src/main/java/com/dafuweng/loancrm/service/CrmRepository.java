package com.dafuweng.loancrm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CrmRepository {
    private static final String STATE_ID = "default";

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public CrmRepository(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public boolean hasBusinessData() {
        return count("crm_user") > 0 || count("customer") > 0 || count("contract") > 0;
    }

    public Map<String, Object> loadSnapshot() {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("params", loadParams());
        snapshot.put("warZones", loadPayloadList("war_zone"));
        snapshot.put("departments", loadPayloadList("department"));
        snapshot.put("users", loadPayloadList("crm_user"));
        snapshot.put("products", loadPayloadList("product"));
        snapshot.put("banks", loadPayloadList("bank"));
        snapshot.put("customers", loadPayloadList("customer"));
        snapshot.put("intentions", loadPayloadList("customer_intention"));
        snapshot.put("negotiations", loadPayloadList("customer_negotiation"));
        snapshot.put("contracts", loadPayloadList("contract"));
        snapshot.put("financeCases", loadPayloadList("finance_case"));
        snapshot.put("serviceFees", loadPayloadList("service_fee"));
        snapshot.put("workLogs", loadPayloadList("work_log"));
        snapshot.put("transfers", loadPayloadList("customer_transfer"));
        return snapshot;
    }

    public Optional<Map<String, Object>> loadLegacySnapshot() {
        List<String> payloads = jdbcTemplate.query(
                "select payload from crm_state where id = ?",
                (rs, rowNum) -> rs.getString("payload"),
                STATE_ID
        );
        if (payloads.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(readMap(payloads.get(0)));
    }

    @Transactional
    public void saveSnapshot(Map<String, Object> snapshot) {
        saveParams(mapValue(snapshot.get("params")));
        saveWarZones(listValue(snapshot.get("warZones")));
        saveDepartments(listValue(snapshot.get("departments")));
        saveUsers(listValue(snapshot.get("users")));
        saveProducts(listValue(snapshot.get("products")));
        saveBanks(listValue(snapshot.get("banks")));
        saveCustomers(listValue(snapshot.get("customers")));
        saveIntentions(listValue(snapshot.get("intentions")));
        saveNegotiations(listValue(snapshot.get("negotiations")));
        saveContracts(listValue(snapshot.get("contracts")));
        saveFinanceCases(listValue(snapshot.get("financeCases")));
        saveServiceFees(listValue(snapshot.get("serviceFees")));
        saveWorkLogs(listValue(snapshot.get("workLogs")));
        saveTransfers(listValue(snapshot.get("transfers")));
    }

    public void audit(String action, String actorId, String entityType, String entityId, Object detail) {
        jdbcTemplate.update(
                "insert into audit_log(id, action, actor_id, entity_type, entity_id, detail, created_at) values (?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID().toString(),
                action,
                blankToNull(actorId),
                blankToNull(entityType),
                blankToNull(entityId),
                toJson(detail),
                Timestamp.from(Instant.now())
        );
    }

    private void saveParams(Map<String, Object> params) {
        jdbcTemplate.update("delete from system_param");
        Timestamp now = Timestamp.from(Instant.now());
        params.forEach((key, value) -> jdbcTemplate.update(
                "insert into system_param(param_key, param_value, updated_at) values (?, ?, ?)",
                key,
                toJson(value),
                now
        ));
    }

    private void saveWarZones(List<Map<String, Object>> items) {
        replace("war_zone", items, item -> jdbcTemplate.update(
                "insert into war_zone(id, name, director_id, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "name"), nullableText(item, "directorId"), toJson(item),
                timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveDepartments(List<Map<String, Object>> items) {
        replace("department", items, item -> jdbcTemplate.update(
                "insert into department(id, name, war_zone_id, manager_id, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "name"), nullableText(item, "warZoneId"), nullableText(item, "managerId"),
                toJson(item), timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveUsers(List<Map<String, Object>> items) {
        replace("crm_user", items, item -> jdbcTemplate.update(
                "insert into crm_user(id, login_name, name, role, department_id, war_zone_id, enabled, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), nullableText(item, "loginName"), text(item, "name"), text(item, "role"),
                nullableText(item, "departmentId"), nullableText(item, "warZoneId"), enabled(item),
                toJson(item), timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveProducts(List<Map<String, Object>> items) {
        replace("product", items, item -> jdbcTemplate.update(
                "insert into product(id, name, bank_scope, max_amount, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "name"), nullableText(item, "bankScope"), decimal(item.get("maxAmount")),
                toJson(item), timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveBanks(List<Map<String, Object>> items) {
        replace("bank", items, item -> jdbcTemplate.update(
                "insert into bank(id, name, region, active, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "name"), nullableText(item, "region"), enabled(item),
                toJson(item), timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveCustomers(List<Map<String, Object>> items) {
        replace("customer", items, item -> jdbcTemplate.update(
                "insert into customer(id, type, name, phone, id_no, company_name, license_no, source, owner_id, department_id, war_zone_id, status, pool_reason, payload, created_at, updated_at, last_contact_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), nullableText(item, "type"), text(item, "name"), text(item, "phone"),
                nullableText(item, "idNo"), nullableText(item, "companyName"), nullableText(item, "licenseNo"), nullableText(item, "source"),
                nullableText(item, "ownerId"), nullableText(item, "departmentId"), nullableText(item, "warZoneId"), text(item, "status"),
                nullableText(item, "poolReason"), toJson(item), timestamp(item.get("createdAt")), updatedAt(item), timestamp(item.get("lastContactAt"))
        ));
    }

    private void saveIntentions(List<Map<String, Object>> items) {
        replace("customer_intention", items, item -> jdbcTemplate.update(
                "insert into customer_intention(id, customer_id, amount, status, created_by, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "customerId"), decimal(item.get("amount")), nullableText(item, "status"),
                nullableText(item, "createdBy"), toJson(item), timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveNegotiations(List<Map<String, Object>> items) {
        replace("customer_negotiation", items, item -> jdbcTemplate.update(
                "insert into customer_negotiation(id, customer_id, actor_id, method, result, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "customerId"), nullableText(item, "actorId"), nullableText(item, "method"),
                nullableText(item, "result"), toJson(item), timestamp(firstPresent(item, "at", "createdAt")), updatedAt(item)
        ));
    }

    private void saveContracts(List<Map<String, Object>> items) {
        replace("contract", items, item -> jdbcTemplate.update(
                "insert into contract(id, contract_no, customer_id, owner_id, department_id, war_zone_id, amount, status, service_fee_expected, service_fee_received, payload, signed_at, submitted_at, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "contractNo"), text(item, "customerId"), nullableText(item, "ownerId"),
                nullableText(item, "departmentId"), nullableText(item, "warZoneId"), decimal(item.get("amount")), text(item, "status"),
                decimal(item.get("serviceFeeExpected")), decimal(item.get("serviceFeeReceived")), toJson(item),
                timestamp(item.get("signedAt")), timestamp(item.get("submittedAt")), timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveFinanceCases(List<Map<String, Object>> items) {
        replace("finance_case", items, item -> jdbcTemplate.update(
                "insert into finance_case(id, contract_id, customer_id, product_id, bank_id, specialist_id, status, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "contractId"), text(item, "customerId"), nullableText(item, "productId"),
                nullableText(item, "bankId"), nullableText(item, "specialistId"), text(item, "status"),
                toJson(item), timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveServiceFees(List<Map<String, Object>> items) {
        replace("service_fee", items, item -> jdbcTemplate.update(
                "insert into service_fee(id, contract_id, customer_id, accountant_id, amount, phase, method, payload, received_at, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "contractId"), text(item, "customerId"), nullableText(item, "accountantId"),
                decimal(item.get("amount")), nullableText(item, "phase"), nullableText(item, "method"),
                toJson(item), timestamp(item.get("receivedAt")), timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveWorkLogs(List<Map<String, Object>> items) {
        replace("work_log", items, item -> jdbcTemplate.update(
                "insert into work_log(id, rep_id, work_date, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "repId"), nullableText(item, "date"), toJson(item),
                timestamp(item.get("createdAt")), updatedAt(item)
        ));
    }

    private void saveTransfers(List<Map<String, Object>> items) {
        replace("customer_transfer", items, item -> jdbcTemplate.update(
                "insert into customer_transfer(id, customer_id, from_owner_id, to_owner_id, by_user_id, reason, payload, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                text(item, "id"), text(item, "customerId"), nullableText(item, "fromOwnerId"), nullableText(item, "toOwnerId"),
                nullableText(item, "byUserId"), nullableText(item, "reason"), toJson(item),
                timestamp(firstPresent(item, "at", "createdAt")), updatedAt(item)
        ));
    }

    private void replace(String table, List<Map<String, Object>> items, RowInserter inserter) {
        List<Object> ids = items.stream()
                .map(item -> text(item, "id"))
                .filter(id -> !id.isBlank())
                .map(id -> (Object) id)
                .toList();
        if (ids.isEmpty()) {
            jdbcTemplate.update("delete from " + table);
            return;
        }
        for (Map<String, Object> item : items) {
            jdbcTemplate.update("delete from " + table + " where id = ?", text(item, "id"));
            inserter.insert(item);
        }
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        jdbcTemplate.update("delete from " + table + " where id not in (" + placeholders + ")", ids.toArray());
    }

    private Map<String, Object> loadParams() {
        Map<String, Object> params = new LinkedHashMap<>();
        jdbcTemplate.query("select param_key, param_value from system_param order by param_key", rs -> {
            params.put(rs.getString("param_key"), readObject(rs.getString("param_value")));
        });
        return params;
    }

    private List<Map<String, Object>> loadPayloadList(String table) {
        return jdbcTemplate.query(
                "select payload from " + table + " order by coalesce(created_at, updated_at), id",
                (rs, rowNum) -> readMap(rs.getString("payload"))
        );
    }

    private int count(String table) {
        Integer count = jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
        return count == null ? 0 : count;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("CRM data cannot be serialized", ex);
        }
    }

    private Map<String, Object> readMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("CRM row payload is not valid JSON", ex);
        }
    }

    private Object readObject(String json) {
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("CRM parameter value is not valid JSON", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listValue(Object value) {
        return value instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> mapValue(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private String text(Map<String, Object> item, String key) {
        Object value = item.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private String nullableText(Map<String, Object> item, String key) {
        return blankToNull(text(item, key));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private boolean enabled(Map<String, Object> item) {
        Object value = item.containsKey("enabled") ? item.get("enabled") : item.get("active");
        if (value == null) {
            return true;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private BigDecimal decimal(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return null;
        }
        return new BigDecimal(String.valueOf(value));
    }

    private Timestamp updatedAt(Map<String, Object> item) {
        Timestamp updatedAt = timestamp(item.get("updatedAt"));
        return updatedAt == null ? Timestamp.from(Instant.now()) : updatedAt;
    }

    private Timestamp timestamp(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return null;
        }
        try {
            return Timestamp.from(Instant.parse(String.valueOf(value)));
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private Object firstPresent(Map<String, Object> item, String first, String second) {
        Object value = item.get(first);
        return value == null || String.valueOf(value).isBlank() ? item.get(second) : value;
    }

    @FunctionalInterface
    private interface RowInserter {
        void insert(Map<String, Object> item);
    }
}
