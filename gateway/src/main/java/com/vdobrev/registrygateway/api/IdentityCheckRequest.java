package com.vdobrev.registrygateway.api;

import com.vdobrev.registrygateway.identity.IdentityQuery;
import com.vdobrev.registrygateway.identity.PersonalNumber;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

record IdentityCheckRequest(
        @Schema(example = "8503141047")
        @NotNull @Egn
        String personalNumber,

        @Schema(example = "645128730")
        @NotNull @Pattern(regexp = "[A-Z0-9]{9}", message = "must be 9 uppercase letters or digits")
        String documentNumber) {

    IdentityQuery toQuery() {
        return new IdentityQuery(new PersonalNumber(personalNumber), documentNumber);
    }

    @Override
    public String toString() {
        return "IdentityCheckRequest[personalNumber=***, documentNumber=***]";
    }
}
