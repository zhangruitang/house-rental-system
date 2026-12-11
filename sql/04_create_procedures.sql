use HouseRentalDB
go
create procedure usp_register_person
    @role nchar(1),
    @login_name nvarchar(64),
    @password_hash varchar(225),
    @id_no varchar(18),
    @full_name nvarchar(80),
    @sex nchar(1),
    @phone varchar(12),
    @account_id int output
as
begin
    set nocount on;
    if @role not in ('T', 'L')
        throw 50001, N'注册只开放租客和房东', 1;
    if exists (select 1 from account where login_name = @login_name)
        throw 50002, N'登录名已存在', 1;
    if exists (select 1 from person where id_no = @id_no)
        throw 50003, N'身份证号已存在', 1;
    insert into account (login_name, password_hash)
    values (@login_name, @password_hash);
    set @account_id = scope_identity();
    insert into person (account_id, id_no, full_name, sex, phone)
    values (@account_id, @id_no, @full_name, @sex, @phone);
    if @role = 'T'
        insert into tenant (account_id) values (@account_id);
    else
        insert into landlord (account_id) values (@account_id);
end
go
create procedure usp_submit_application
    @tenant_id int,
    @unit_no varchar(9),
    @start_on date,
    @end_on date,
    @app_id bigint output
as
begin
    set nocount on;
    if not exists (select 1 from tenant where account_id = @tenant_id)
        throw 50010, N'只有租客才能提交申请', 1;
    if @start_on >= @end_on
        throw 50011, N'起租日必须早于退租日', 1;
    if not exists (select 1 from property where unit_no = @unit_no)
        throw 50012, N'房源不存在', 1;
    if exists (
        select 1 from application
        where unit_no = @unit_no and tenant_no = @tenant_id
          and start_on = @start_on and end_on = @end_on
    )
        throw 50013, N'同一房源、同一租期你已经提交过申请', 1;
    if exists (
        select 1 from application a
        join review r on r.app_id = a.app_id and r.decision = 'A'
        where a.tenant_no = @tenant_id
          and a.end_on > cast(getdate() as date)
    )
        throw 50014, N'你已有审核通过或尚未结束租期的房源，暂不能同时申请另一套房', 1;
    if exists (
        select 1 from application a
        join lease l on l.app_id = a.app_id
        where a.unit_no = @unit_no
          and a.start_on < @end_on and @start_on < a.end_on
    )
        throw 50015, N'该租期已被成交记录占用', 1;
    delete from application
    where tenant_no = @tenant_id
      and app_id not in (select app_id from review);
    insert into application (unit_no, tenant_no, start_on, end_on, quoted_rent)
    values (
        @unit_no,
        @tenant_id,
        @start_on,
        @end_on,
        (select ask_rent from property where unit_no = @unit_no)
    );
    set @app_id = scope_identity();
end
go
create procedure usp_review_application
    @landlord_id int,
    @app_id bigint,
    @decision char(1),
    @note nvarchar(240) = null
as
begin
    set nocount on;
    if not exists (select 1 from landlord where account_id = @landlord_id)
        throw 50020, N'只有房东才能审核申请', 1;
    if not exists (select 1 from application where app_id = @app_id)
        throw 50021, N'申请不存在', 1;
    if exists (select 1 from review where app_id = @app_id)
        throw 50022, N'该申请已经审核过', 1;
    if @decision not in ('A', 'R')
        throw 50024, N'审核结果只能是同意或拒绝', 1;
    insert into review (app_id, reviewer_id, decision, note)
    values (@app_id, @landlord_id, @decision, @note);
end
go
create procedure usp_record_lease
    @agent_id int,
    @app_id bigint,
    @deal_rent decimal(12,2)
as
begin
    set nocount on;
    if not exists (select 1 from agent where account_id = @agent_id)
        throw 50030, N'只有中介才能登记成交', 1;
    if not exists (select 1 from review where app_id = @app_id and decision = 'A')
        throw 50031, N'只有已通过审核的申请才能登记成交', 1;
    if exists (select 1 from lease where app_id = @app_id)
        throw 50032, N'该申请已经登记过成交', 1;
    if @deal_rent <= 0
        throw 50034, N'成交月租必须大于 0', 1;
    insert into lease (app_id, recorded_by, deal_rent)
    values (@app_id, @agent_id, @deal_rent);
end
go
create procedure usp_save_property
    @unit_no varchar(9),
    @owner_id int,
    @agent_id int,
    @layout_name nvarchar(50),
    @area_m2 decimal(10,2),
    @kind nvarchar(8),
    @ask_rent decimal(12,2),
    @location nvarchar(240),
    @description nvarchar(max) = null,
    @create bit
as
begin
    set nocount on;
    if @create = 1
    begin
        if exists (select 1 from property where unit_no = @unit_no)
            throw 50040, N'房产编号已存在', 1;
        insert into property (unit_no, owner_id, agent_id, layout_name, area_m2, kind, ask_rent, location, description)
        values (@unit_no, @owner_id, @agent_id, @layout_name, @area_m2, @kind, @ask_rent, @location, @description);
    end
    else
    begin
        if not exists (select 1 from property where unit_no = @unit_no)
            throw 50041, N'房产不存在', 1;
        if exists (select 1 from application where unit_no = @unit_no)
           and (select owner_id from property where unit_no = @unit_no) <> @owner_id
            throw 50042, N'已有申请记录的房产不能更换房东', 1;
        update property
        set owner_id = @owner_id,
            agent_id = @agent_id,
            layout_name = @layout_name,
            area_m2 = @area_m2,
            kind = @kind,
            ask_rent = @ask_rent,
            location = @location,
            description = @description
        where unit_no = @unit_no;
    end
end
go
