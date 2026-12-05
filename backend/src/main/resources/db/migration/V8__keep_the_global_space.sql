-- The GLOBAL space is the root of everything (its workflows, properties, settings and grants
-- apply to all spaces), so it can never be archived or deleted. The API refuses both; these rules
-- keep it that way for any other code too.
alter table space
    add constraint ck_space_global_not_archived check (kind <> 'GLOBAL' or archived_at is null);

create function space_keep_global() returns trigger
    language plpgsql as
$$
begin
    raise exception 'The global space % cannot be deleted', old.id
        using errcode = 'check_violation', constraint = 'ck_space_global_not_deleted';
end;
$$;

create trigger trg_space_keep_global
    before delete on space
    for each row
    when (old.kind = 'GLOBAL')
execute function space_keep_global();
