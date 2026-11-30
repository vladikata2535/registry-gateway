create table identity_check
(
    id                     uuid                     primary key,
    masked_personal_number varchar(10)              not null,
    document_number_hash   varchar(64)              not null,
    status                 varchar(20)              not null,
    error_code             varchar(40),
    source                 varchar(10)              not null,
    latency_ms             bigint                   not null,
    client_ip              varchar(45),
    created_at             timestamp with time zone not null
);

create index idx_identity_check_created_at on identity_check (created_at);
create index idx_identity_check_status on identity_check (status);
