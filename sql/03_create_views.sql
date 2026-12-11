use HouseRentalDB
go
create view v_account_role as
select a.account_id,
       a.login_name,
       a.password_hash,
       case
           when t.account_id is not null then N'租客'
           when l.account_id is not null then N'房东'
           when g.account_id is not null then N'中介'
           when m.account_id is not null then N'管理员'
       end as role_name,
       p.id_no,
       p.full_name,
       p.sex,
       p.phone,
       p.avatar_image_id,
       g.staff_no,
       g.company_no
from account a
left join person p on p.account_id = a.account_id
left join tenant t on t.account_id = a.account_id
left join landlord l on l.account_id = a.account_id
left join agent g on g.account_id = a.account_id
left join admin_user m on m.account_id = a.account_id
go
create view v_property as
select p.unit_no,
       p.owner_id,
       p.agent_id,
       p.layout_name,
       p.area_m2,
       p.kind,
       p.ask_rent,
       p.location,
       p.description,
       op.full_name as owner_name,
       op.phone as owner_phone,
       gp.full_name as agent_name,
       gp.phone as agent_phone,
       c.company_no,
       c.company_name,
       case
           when exists (
               select 1
               from lease le
               join application a on a.app_id = le.app_id
               where a.unit_no = p.unit_no
                 and cast(getdate() as date) >= a.start_on
                 and cast(getdate() as date) < a.end_on
           ) then N'在租'
           else N'空置'
       end as occupied
from property p
join landlord lo on lo.account_id = p.owner_id
join person op on op.account_id = lo.account_id
join agent g on g.account_id = p.agent_id
join person gp on gp.account_id = g.account_id
join company c on c.company_no = g.company_no
go
create view v_application as
select a.app_id,
       a.unit_no,
       a.tenant_no,
       a.start_on,
       a.end_on,
       a.quoted_rent,
       a.applied_at,
       tp.full_name as tenant_name,
       tp.phone as tenant_phone,
       p.location,
       p.layout_name,
       p.area_m2,
       p.kind,
       p.ask_rent,
       p.owner_id,
       p.agent_id,
       case
           when le.app_id is not null then N'已成交'
           when r.decision = 'R' then N'已拒绝'
           when r.decision = 'A' then N'已通过待成交'
           else N'待审核'
       end as progress,
       r.reviewer_id,
       r.review_at,
       r.note,
       le.recorded_by,
       le.deal_rent,
       le.recorded_at
from application a
join tenant t on t.account_id = a.tenant_no
join person tp on tp.account_id = t.account_id
join property p on p.unit_no = a.unit_no
left join review r on r.app_id = a.app_id
left join lease le on le.app_id = a.app_id
go
