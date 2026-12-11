use HouseRentalDB
go
create trigger tr_review_check_owner on review
after insert, update
as
begin
    set nocount on;
    if exists (select 1 from deleted)
        throw 50060, N'审核和成交记录不允许修改', 1;
    if exists (
        select 1
        from inserted i
        join application a on a.app_id = i.app_id
        join property p on p.unit_no = a.unit_no
        where i.reviewer_id <> p.owner_id
    )
    begin
        raiserror(N'审核人必须是该房产的房东', 16, 1);
        rollback transaction;
        return;
    end
end
go
create trigger tr_lease_check on lease
after insert, update
as
begin
    set nocount on;
    if exists (select 1 from deleted)
        throw 50060, N'审核和成交记录不允许修改', 1;
    declare @locked_unit varchar(9);
    select @locked_unit = p.unit_no
    from property p with (updlock, holdlock)
    join application a on a.unit_no = p.unit_no
    join inserted i on i.app_id = a.app_id;
    if exists (select 1 from inserted i join review r on r.app_id = i.app_id where r.decision <> 'A')
        throw 50031, N'只有已通过审核的申请才能登记成交', 1;
    if exists (
        select 1
        from inserted i
        join application a on a.app_id = i.app_id
        join property p on p.unit_no = a.unit_no
        where i.recorded_by <> p.agent_id
    )
    begin
        raiserror(N'成交经办人必须是该房源的受托中介', 16, 1);
        rollback transaction;
        return;
    end
    if exists (
        select 1
        from inserted i
        join application cur on cur.app_id = i.app_id
        join lease l on l.app_id <> i.app_id
        join application old_app on old_app.app_id = l.app_id
        where old_app.unit_no = cur.unit_no
          and cur.start_on < old_app.end_on
          and old_app.start_on < cur.end_on
    )
    begin
        raiserror(N'同一房产的成交租期不能重叠', 16, 1);
        rollback transaction;
        return;
    end
end
go
