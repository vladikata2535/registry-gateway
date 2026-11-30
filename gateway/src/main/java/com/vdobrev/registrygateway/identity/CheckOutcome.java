package com.vdobrev.registrygateway.identity;

public sealed interface CheckOutcome {

    record Completed(CheckStatus status, ResultSource source) implements CheckOutcome {
    }

    record Failed(String errorCode) implements CheckOutcome {
    }
}
