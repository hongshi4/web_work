create table war_zone (
  id varchar(40) primary key,
  name varchar(80) not null,
  director_id varchar(40)
);

create table department (
  id varchar(40) primary key,
  name varchar(80) not null,
  war_zone_id varchar(40) not null,
  manager_id varchar(40)
);

create table user_account (
  id varchar(40) primary key,
  name varchar(80) not null,
  role varchar(40) not null,
  department_id varchar(40),
  war_zone_id varchar(40),
  enabled boolean not null default true
);

create table customer (
  id varchar(40) primary key,
  type varchar(20) not null,
  name varchar(120) not null,
  phone varchar(40) not null,
  id_no varchar(80),
  company_name varchar(160),
  license_no varchar(100),
  source varchar(80),
  owner_id varchar(40),
  department_id varchar(40),
  war_zone_id varchar(40),
  status varchar(30) not null,
  pool_reason varchar(200),
  created_at timestamp not null,
  updated_at timestamp not null,
  last_contact_at timestamp
);

create unique index uk_customer_phone on customer(phone);
create index idx_customer_owner on customer(owner_id);
create index idx_customer_status on customer(status);
create index idx_customer_scope on customer(war_zone_id, department_id);

create table customer_note (
  id varchar(40) primary key,
  customer_id varchar(40) not null,
  by_user_id varchar(40) not null,
  content varchar(1000) not null,
  created_at timestamp not null
);

create table negotiation_record (
  id varchar(40) primary key,
  customer_id varchar(40) not null,
  actor_id varchar(40) not null,
  method varchar(40),
  result varchar(80),
  summary varchar(2000),
  next_at timestamp,
  created_at timestamp not null
);

create table loan_intention (
  id varchar(40) primary key,
  customer_id varchar(40) not null,
  amount decimal(18, 2) not null,
  purpose varchar(200),
  expected_date date,
  probability int,
  status varchar(40),
  created_by varchar(40),
  created_at timestamp not null
);

create table loan_contract (
  id varchar(40) primary key,
  contract_no varchar(80) not null,
  customer_id varchar(40) not null,
  owner_id varchar(40) not null,
  department_id varchar(40),
  war_zone_id varchar(40),
  amount decimal(18, 2) not null,
  status varchar(40) not null,
  service_fee_expected decimal(18, 2) not null,
  service_fee_received decimal(18, 2) not null default 0,
  signed_at timestamp not null,
  submitted_at timestamp,
  created_at timestamp not null,
  updated_at timestamp not null
);

create table contract_attachment (
  id varchar(40) primary key,
  contract_id varchar(40) not null,
  name varchar(120) not null,
  type varchar(40) not null,
  object_key varchar(300) not null,
  created_at timestamp not null
);

create table finance_case (
  id varchar(40) primary key,
  contract_id varchar(40) not null,
  customer_id varchar(40) not null,
  product_id varchar(40),
  bank_id varchar(40),
  specialist_id varchar(40),
  status varchar(40) not null,
  created_at timestamp not null,
  updated_at timestamp not null
);

create table finance_review (
  id varchar(40) primary key,
  finance_case_id varchar(40) not null,
  actor_id varchar(40) not null,
  step varchar(80) not null,
  result varchar(40) not null,
  comment varchar(1000),
  created_at timestamp not null
);

create table loan_disbursement (
  id varchar(40) primary key,
  finance_case_id varchar(40) not null,
  contract_amount decimal(18, 2) not null,
  approved_amount decimal(18, 2) not null,
  bank_ref varchar(120),
  released_at timestamp not null
);

create table service_fee (
  id varchar(40) primary key,
  contract_id varchar(40) not null,
  customer_id varchar(40) not null,
  phase varchar(40) not null,
  amount decimal(18, 2) not null,
  method varchar(40),
  accountant_id varchar(40),
  received_at timestamp not null,
  remark varchar(500)
);

create table work_log (
  id varchar(40) primary key,
  rep_id varchar(40) not null,
  work_date date not null,
  call_count int not null default 0,
  valid_call_count int not null default 0,
  intention_customer_count int not null default 0,
  meeting_customer_count int not null default 0,
  signed_customer_count int not null default 0,
  note varchar(1000),
  created_at timestamp not null,
  updated_at timestamp
);

create table customer_transfer (
  id varchar(40) primary key,
  customer_id varchar(40) not null,
  from_owner_id varchar(40),
  to_owner_id varchar(40),
  by_user_id varchar(40) not null,
  reason varchar(300),
  created_at timestamp not null
);
