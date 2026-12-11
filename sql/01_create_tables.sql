use master
go
if db_id('HouseRentalDB') is not null
begin
    alter database HouseRentalDB set single_user with rollback immediate
    drop database HouseRentalDB
end
go
create database HouseRentalDB
go
use HouseRentalDB
go
create table image (
    image_id int identity(1,1) primary key,
    content varbinary(max) not null,
    content_type varchar(20) not null default 'image/jpeg',
    uploaded_at datetime2(0) not null default sysutcdatetime()
)
go
create table account (
    account_id int identity(1,1) primary key,
    login_name nvarchar(64) not null,
    password_hash varchar(225) not null,
    constraint uq_account_login_name unique (login_name)
)
go
create table person (
    account_id int primary key,
    id_no varchar(18) not null,
    full_name nvarchar(80) not null,
    sex nchar(1) not null,
    phone varchar(12) not null,
    avatar_image_id int null,
    constraint fk_person_account foreign key (account_id) references account(account_id),
    constraint uq_person_id_no unique (id_no),
    constraint ck_person_id_no check (
        len(id_no) = 18
        and id_no like '[1-9]' + replicate('[0-9]', 16) + '[0-9X]'
    ),
    constraint ck_person_birth_date check (try_convert(date, substring(id_no, 7, 8), 112) is not null),
    constraint ck_person_sex check (sex in (N'男', N'女')),
    constraint ck_person_phone check (len(phone) in (11, 12) and phone not like '%[^0-9]%'),
    constraint fk_person_avatar foreign key (avatar_image_id) references image(image_id)
)
go
create table tenant (
    account_id int primary key,
    constraint fk_tenant_person foreign key (account_id) references person(account_id)
)
go
create table landlord (
    account_id int primary key,
    constraint fk_landlord_person foreign key (account_id) references person(account_id)
)
go
create table admin_user (
    account_id int primary key,
    constraint fk_admin_user_account foreign key (account_id) references account(account_id)
)
go
create table company (
    company_no varchar(8) primary key,
    company_name nvarchar(120) not null,
    legal_name nvarchar(80) not null,
    phone varchar(12) not null,
    intro nvarchar(1000) null,
    constraint ck_company_no check (len(company_no) = 8 and company_no not like '%[^0-9]%'),
    constraint ck_company_phone check (len(phone) in (11, 12) and phone not like '%[^0-9]%')
)
go
create table agent (
    account_id int primary key,
    staff_no varchar(4) not null,
    company_no varchar(8) not null,
    constraint fk_agent_person foreign key (account_id) references person(account_id),
    constraint fk_agent_company foreign key (company_no) references company(company_no),
    constraint uq_agent_staff_no unique (staff_no),
    constraint ck_agent_staff_no check (len(staff_no) = 4 and staff_no not like '%[^0-9]%')
)
go
create table property (
    unit_no varchar(9) primary key,
    owner_id int not null,
    agent_id int not null,
    layout_name nvarchar(50) not null,
    area_m2 decimal(10,2) not null,
    kind nvarchar(8) not null,
    ask_rent decimal(12,2) not null,
    location nvarchar(240) not null,
    description nvarchar(max) null,
    constraint fk_property_owner foreign key (owner_id) references landlord(account_id),
    constraint fk_property_agent foreign key (agent_id) references agent(account_id),
    constraint ck_property_unit_no check (len(unit_no) = 9 and unit_no not like '%[^0-9]%'),
    constraint ck_property_area check (area_m2 > 0),
    constraint ck_property_rent check (ask_rent > 0),
    constraint ck_property_kind check (kind in (N'住宅', N'公寓', N'商业用地'))
)
go
create table application (
    app_id bigint identity(1,1) primary key,
    unit_no varchar(9) not null,
    tenant_no int not null,
    start_on date not null,
    end_on date not null,
    quoted_rent decimal(12,2) not null,
    applied_at datetime2(0) not null default sysutcdatetime(),
    constraint fk_application_property foreign key (unit_no) references property(unit_no),
    constraint fk_application_tenant foreign key (tenant_no) references tenant(account_id),
    constraint ck_application_date check (start_on < end_on),
    constraint ck_application_rent check (quoted_rent > 0),
    constraint uq_application_period unique (unit_no, tenant_no, start_on, end_on)
)
go
create table review (
    app_id bigint primary key,
    reviewer_id int not null,
    decision char(1) not null,
    review_at datetime2(0) not null default sysutcdatetime(),
    note nvarchar(240) null,
    constraint fk_review_application foreign key (app_id) references application(app_id),
    constraint fk_review_landlord foreign key (reviewer_id) references landlord(account_id),
    constraint ck_review_decision check (decision in ('A', 'R'))
)
go
create table lease (
    app_id bigint primary key,
    recorded_by int not null,
    deal_rent decimal(12,2) not null,
    recorded_at datetime2(0) not null default sysutcdatetime(),
    constraint fk_lease_review foreign key (app_id) references review(app_id),
    constraint fk_lease_agent foreign key (recorded_by) references agent(account_id),
    constraint ck_lease_rent check (deal_rent > 0)
)
go
create table facility (
    facility_code tinyint primary key,
    facility_name nvarchar(20) not null
)
go
create table property_facility (
    unit_no varchar(9) not null,
    facility_code tinyint not null,
    constraint pk_property_facility primary key (unit_no, facility_code),
    constraint fk_property_facility_property foreign key (unit_no) references property(unit_no),
    constraint fk_property_facility_facility foreign key (facility_code) references facility(facility_code)
)
go
create table property_tag (
    unit_no varchar(9) not null,
    tag nvarchar(20) not null,
    constraint pk_property_tag primary key (unit_no, tag),
    constraint fk_property_tag_property foreign key (unit_no) references property(unit_no)
)
go
create table property_photo (
    unit_no varchar(9) not null,
    photo_no int not null,
    image_id int not null,
    is_cover bit not null default 0,
    constraint pk_property_photo primary key (unit_no, photo_no),
    constraint fk_property_photo_property foreign key (unit_no) references property(unit_no),
    constraint fk_property_photo_image foreign key (image_id) references image(image_id)
)
go
