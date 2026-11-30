package com.vdobrev.registrygateway.api;

import com.vdobrev.registrygateway.identity.IdentityCheckService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/identity-checks")
class IdentityCheckController {

    private final IdentityCheckService identityCheckService;

    IdentityCheckController(IdentityCheckService identityCheckService) {
        this.identityCheckService = identityCheckService;
    }

    @PostMapping
    IdentityCheckResponse check(@Valid @RequestBody IdentityCheckRequest request, HttpServletRequest httpRequest) {
        var result = identityCheckService.check(request.toQuery(), httpRequest.getRemoteAddr());
        return IdentityCheckResponse.from(result);
    }
}
