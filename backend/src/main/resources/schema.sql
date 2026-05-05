create table if not exists system_param (
  param_key varchar(80) primary key,
  param_value longtext not null,
  updated_at timestamp not null
);

create table if not exists war_zone (
  id varchar(40) primary key,
  name varchar(120) not null,
  director_id varchar(40),
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null
);

create table if not exists department (
  id varchar(40) primary key,
  name varchar(120) not null,
  war_zone_id varchar(40),
  manager_id varchar(40),
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null,
  key idx_department_zone (war_zone_id)
);

create table if not exists crm_user (
  id varchar(40) primary key,
  login_name varchar(80),
  name varchar(120) not null,
  role varchar(40) not null,
  department_id varchar(40),
  war_zone_id varchar(40),
  enabled boolean not null default true,
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null,
  unique key uk_crm_user_login (login_name),
  key idx_crm_user_scope (role, war_zone_id, department_id)
);

create table if not exists product (
  id varchar(40) primary key,
  name varchar(120) not null,
  bank_scope varchar(80),
  max_amount decimal(18, 2),
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null
);

create table if not exists bank (
  id varchar(40) primary key,
  name varchar(160) not null,
  region varchar(80),
  active boolean not null default true,
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null
);

create table if not exists customer (
  id varchar(40) primary key,
  type varchar(40),
  name varchar(120) not null,
  phone varchar(40) not null,
  id_no varchar(80),
  company_name varchar(160),
  license_no varchar(120),
  source varchar(80),
  owner_id varchar(40),
  department_id varchar(40),
  war_zone_id varchar(40),
  status varchar(40) not null,
  pool_reason varchar(255),
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null,
  last_contact_at timestamp,
  key idx_customer_scope (war_zone_id, department_id, status),
  key idx_customer_owner (owner_id),
  key idx_customer_phone (phone),
  key idx_customer_id_no (id_no)
);

create table if not exists customer_intention (
  id varchar(40) primary key,
  customer_id varchar(40) not null,
  amount decimal(18, 2),
  status varchar(40),
  created_by varchar(40),
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null,
  key idx_intention_customer (customer_id)
);

create table if not exists customer_negotiation (
  id varchar(40) primary key,
  customer_id varchar(40) not null,
  actor_id varchar(40),
  method varchar(40),
  result varchar(80),
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null,
  key idx_negotiation_customer (customer_id)
);

create table if not exists contract (
  id varchar(40) primary key,
  contract_no varchar(80) not null,
  customer_id varchar(40) not null,
  owner_id varchar(40),
  department_id varchar(40),
  war_zone_id varchar(40),
  amount decimal(18, 2),
  status varchar(40) not null,
  service_fee_expected decimal(18, 2),
  service_fee_received decimal(18, 2),
  payload longtext not null,
  signed_at timestamp,
  submitted_at timestamp,
  created_at timestamp,
  updated_at timestamp not null,
  key idx_contract_customer (customer_id),
  key idx_contract_scope (war_zone_id, department_id, status)
);

create table if not exists finance_case (
  id varchar(40) primary key,
  contract_id varchar(40) not null,
  customer_id varchar(40) not null,
  product_id varchar(40),
  bank_id varchar(40),
  specialist_id varchar(40),
  status varchar(40) not null,
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null,
  key idx_finance_case_contract (contract_id),
  key idx_finance_case_customer (customer_id),
  key idx_finance_case_status (status)
);

create table if not exists service_fee (
  id varchar(40) primary key,
  contract_id varchar(40) not null,
  customer_id varchar(40) not null,
  accountant_id varchar(40),
  amount decimal(18, 2) not null,
  phase varchar(80),
  method varchar(80),
  payload longtext not null,
  received_at timestamp,
  created_at timestamp,
  updated_at timestamp not null,
  key idx_service_fee_contract (contract_id),
  key idx_service_fee_customer (customer_id)
);

create table if not exists work_log (
  id varchar(40) primary key,
  rep_id varchar(40) not null,
  work_date varchar(20),
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null,
  key idx_work_log_rep (rep_id, work_date)
);

create table if not exists customer_transfer (
  id varchar(40) primary key,
  customer_id varchar(40) not null,
  from_owner_id varchar(40),
  to_owner_id varchar(40),
  by_user_id varchar(40),
  reason varchar(255),
  payload longtext not null,
  created_at timestamp,
  updated_at timestamp not null,
  key idx_transfer_customer (customer_id)
);

create table if not exists audit_log (
  id varchar(40) primary key,
  action varchar(80) not null,
  actor_id varchar(40),
  entity_type varchar(60),
  entity_id varchar(40),
  detail longtext,
  created_at timestamp not null,
  key idx_audit_entity (entity_type, entity_id),
  key idx_audit_actor (actor_id, created_at)
);

-- Legacy table kept only so existing crm_state payloads can be migrated into
-- the normalized business tables on first startup after the upgrade.
create table if not exists crm_state (
  id varchar(40) primary key,
  payload longtext not null,
  updated_at timestamp not null
);
