-- Deleted files can be restored until housekeeping purges them (30 days). Remember who deleted
-- them, so the restore list can show it.
alter table attachment
    add column deleted_by uuid;

alter table attachment
    add constraint fk_attachment_deleted_by foreign key (deleted_by) references app_user (id) on delete set null;

create index ix_attachment_deleted on attachment (space_id, deleted_at) where deleted_at is not null;
