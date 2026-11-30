package com.vdobrev.registrygateway.api;

import com.vdobrev.registrygateway.identity.EgnValidator;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

class EgnConstraintValidator implements ConstraintValidator<Egn, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || EgnValidator.isValid(value);
    }
}
