use HouseRentalDB
go
create index ix_property_owner on property(owner_id)
go
create index ix_property_agent on property(agent_id)
go
create index ix_application_unit on application(unit_no)
go
create index ix_application_tenant on application(tenant_no)
go
create index ix_review_reviewer on review(reviewer_id)
go
create index ix_lease_recorder on lease(recorded_by)
go
