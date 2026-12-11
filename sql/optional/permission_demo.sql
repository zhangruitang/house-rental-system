use HouseRentalDB
go
if exists (select 1 from sys.database_principals where name = 'demo_tenant')
    drop user demo_tenant
go
if exists (select 1 from sys.database_principals where name = 'demo_landlord')
    drop user demo_landlord
go
if exists (select 1 from sys.database_principals where name = 'demo_agent')
    drop user demo_agent
go
if exists (select 1 from sys.database_principals where name = 'demo_admin')
    drop user demo_admin
go
create user demo_tenant without login
create user demo_landlord without login
create user demo_agent without login
create user demo_admin without login
go
grant select on v_property to demo_tenant
grant select on v_property to demo_landlord
grant select on v_application to demo_agent
grant select on v_property to demo_admin
grant select on v_application to demo_admin
go
deny delete on account to demo_tenant
deny insert, update, delete on property to demo_agent
go
