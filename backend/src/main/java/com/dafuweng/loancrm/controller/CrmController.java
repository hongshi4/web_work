package com.dafuweng.loancrm.controller;

import com.dafuweng.loancrm.service.CrmStore;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CrmController {
    private final CrmStore store;

    public CrmController(CrmStore store) {
        this.store = store;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("ok", true, "name", "大富翁金融服务公司", "time", Instant.now().toString());
    }

    @GetMapping("/auth/captcha")
    public Map<String, Object> captcha() {
        return store.captcha();
    }

    @GetMapping("/auth/options")
    public Map<String, Object> authOptions() {
        return store.authOptions();
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, Object> body) {
        return store.login(body);
    }

    @PostMapping("/auth/register")
    public Map<String, Object> register(@RequestBody Map<String, Object> body) {
        return store.register(body);
    }

    @GetMapping("/bootstrap")
    public Map<String, Object> bootstrap(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "u-gm") String actorId
    ) {
        return store.bootstrap(actorId, authorization);
    }

    @GetMapping("/customers")
    public Map<String, Object> customers(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "u-gm") String actorId,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "200") int size
    ) {
        return store.customers(actorId, keyword, status, page, size, authorization);
    }

    @GetMapping("/customers/check")
    public Map<String, Object> checkCustomer(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam String keyword
    ) {
        return store.checkCustomer(keyword, authorization);
    }

    @PostMapping("/customers")
    public Map<String, Object> createCustomer(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.createCustomer(body, authorization));
    }

    @PostMapping("/customers/{customerId}/negotiations")
    public Map<String, Object> addNegotiation(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String customerId,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.addNegotiation(customerId, body, authorization));
    }

    @PostMapping("/customers/{customerId}/intentions")
    public Map<String, Object> addIntention(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String customerId,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.addIntention(customerId, body, authorization));
    }

    @PostMapping("/customers/{customerId}/notes")
    public Map<String, Object> addNote(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String customerId,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.addNote(customerId, body, authorization));
    }

    @PostMapping("/customers/{customerId}/move-to-pool")
    public Map<String, Object> moveToPool(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String customerId,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.moveToPool(customerId, body, authorization));
    }

    @PostMapping("/contracts")
    public Map<String, Object> signContract(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.signContract(body, authorization));
    }

    @PostMapping(value = "/contracts/{contractId}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> uploadContractAttachments(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String contractId,
            @RequestParam("files") List<MultipartFile> files
    ) {
        return Map.of("items", store.uploadContractAttachments(contractId, files, authorization));
    }

    @PostMapping("/contracts/{contractId}/submit-finance")
    public Map<String, Object> submitFinance(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable String contractId,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.submitFinance(contractId, body, authorization));
    }

    @PostMapping("/finance/audits")
    public Map<String, Object> audit(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.audit(body, authorization));
    }

    @PostMapping("/finance/disbursements")
    public Map<String, Object> disbursement(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.disbursement(body, authorization));
    }

    @PostMapping("/service-fees")
    public Map<String, Object> serviceFee(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.serviceFee(body, authorization));
    }

    @PostMapping("/work-logs")
    public Map<String, Object> workLog(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.workLog(body, authorization));
    }

    @PostMapping("/transfers")
    public Map<String, Object> transfer(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.transfer(body, authorization));
    }

    @PostMapping("/digital-customer/chat")
    public Map<String, Object> digitalCustomerChat(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return store.digitalCustomerChat(body, authorization);
    }

    @PostMapping("/pool/auto-transfer")
    public Map<String, Object> autoTransfer(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("moved", store.autoTransfer(body, authorization));
    }

    @PostMapping("/pool/claim")
    public Map<String, Object> claimPool(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody Map<String, Object> body
    ) {
        return Map.of("item", store.claimPool(body, authorization));
    }

    @GetMapping("/reports/performance")
    public Map<String, Object> performance(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "u-gm") String actorId
    ) {
        return Map.of("items", store.performance(actorId, authorization));
    }
}
