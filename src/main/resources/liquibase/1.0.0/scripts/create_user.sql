create user tenant_user with password 'tenant';

alter user tenant_user set search_path to tenant_service;

grant usage on schema tenant_service to tenant_user;

grant select, insert, update, delete on all tables in schema tenant_service to tenant_user;
grant usage, select on all sequences in schema tenant_service to tenant_user;

alter default privileges in schema tenant_service grant select, insert, update, delete on tables to tenant_user;
alter default privileges in schema tenant_service grant select, usage on sequences to tenant_user;
