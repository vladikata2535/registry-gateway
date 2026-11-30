package com.vdobrev.registrygateway.api;

import com.vdobrev.registrygateway.identity.IdentityQuery;
import com.vdobrev.registrygateway.identity.PersonalNumber;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

record IdentityCheckRequest(
        @NotNull @Egn
        String personalNumber,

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
