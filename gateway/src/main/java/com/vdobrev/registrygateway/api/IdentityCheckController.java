package com.vdobrev.registrygateway.api;

import com.vdobrev.registrygateway.audit.AuditSearch;
import com.vdobrev.registrygateway.audit.AuditService;
import com.vdobrev.registrygateway.audit.AuditStatus;
import com.vdobrev.registrygateway.identity.IdentityCheckService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/identity-checks")
@Tag(name = "Identity checks")
class IdentityCheckController {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt");

    private final IdentityCheckService identityCheckService;
    private final AuditService auditService;

    IdentityCheckController(IdentityCheckService identityCheckService, AuditService auditService) {
        this.identityCheckService = identityCheckService;
        this.auditService = auditService;
    }

    @PostMapping
    @Operation(summary = "Verify a person by personal number and identity document number")
    IdentityCheckResponse check(@Valid @RequestBody IdentityCheckRequest request, HttpServletRequest httpRequest) {
        var result = identityCheckService.check(request.toQuery(), httpRequest.getRemoteAddr());
        return IdentityCheckResponse.from(result);
    }

    @GetMapping("/{checkId}")
    @Operation(summary = "Read a stored check from the audit log")
    StoredCheckResponse find(@PathVariable UUID checkId) {
        return auditService.find(checkId)
                .map(StoredCheckResponse::from)
                .orElseThrow(() -> new CheckNotFoundException(checkId));
    }

    @GetMapping
    @Operation(summary = "Browse past checks, newest first")
    PageResponse<StoredCheckResponse> history(
            @RequestParam(required = false) @Nullable Instant from,
            @RequestParam(required = false) @Nullable Instant to,
            @RequestParam(required = false) @Nullable AuditStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var entries = auditService.search(new AuditSearch(from, to, status), PageRequest.of(page, size, NEWEST_FIRST));
        return PageResponse.from(entries, StoredCheckResponse::from);
    }
}
