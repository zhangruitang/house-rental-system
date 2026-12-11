use master
go
-- 部署前在此填写自己的数据库登录密码，并在本机 db.properties 中填写相同密码。
declare @app_password nvarchar(128) = N'';
if @app_password = N''
    throw 51000, N'请先填写 @app_password 后再创建数据库登录。', 1;
-- 密码校验通过后才替换现有账号，避免空模板影响已有连接。
if exists (select 1 from HouseRentalDB.sys.database_principals where name = 'rental_app')
    exec HouseRentalDB.sys.sp_executesql N'drop user rental_app';
if exists (select 1 from sys.sql_logins where name = 'rental_app')
    drop login rental_app;
declare @create_login_sql nvarchar(max) =
    N'create login rental_app with password = ' + quotename(@app_password, '''') + N', check_policy = on';
exec (@create_login_sql);
go
use HouseRentalDB
go
create user rental_app for login rental_app
go
alter role db_datareader add member rental_app
alter role db_datawriter add member rental_app
alter role db_backupoperator add member rental_app
grant execute to rental_app
go
