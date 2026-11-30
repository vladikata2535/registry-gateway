package com.vdobrev.registrygateway.api;

import java.util.UUID;

class CheckNotFoundException extends RuntimeException {

    CheckNotFoundException(UUID checkId) {
        super("No identity check found with id " + checkId);
    }
}
