create database if not exists dafuweng_crm
  default character set utf8mb4
  default collate utf8mb4_unicode_ci;

create user if not exists 'dafuweng'@'localhost' identified by 'Dafuweng@123456';
grant all privileges on dafuweng_crm.* to 'dafuweng'@'localhost';
flush privileges;
