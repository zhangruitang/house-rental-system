use master
go
declare @backup_dir nvarchar(4000)
set @backup_dir = cast(serverproperty('InstanceDefaultBackupPath') as nvarchar(4000))
if @backup_dir is null
    set @backup_dir = N'C:\ProgramData\'
if right(@backup_dir, 1) <> '\'
    set @backup_dir = @backup_dir + '\'
declare @backup_file nvarchar(4000)
set @backup_file = @backup_dir + N'HouseRentalDB.bak'
backup database HouseRentalDB to disk = @backup_file with init
go
