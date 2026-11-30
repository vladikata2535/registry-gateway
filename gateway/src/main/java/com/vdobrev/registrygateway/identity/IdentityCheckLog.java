package com.vdobrev.registrygateway.identity;

public interface IdentityCheckLog {

    void record(CheckLogEntry entry);
}
