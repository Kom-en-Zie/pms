-- Up to when each person has read a task's comments, for the unread dot on its conversation.
-- A row appears the first time someone opens the comments; it only ever moves forward.
create table task_comment_read (
    task_id    uuid        not null,
    user_id    uuid        not null,
    read_up_to timestamptz not null,
    constraint pk_task_comment_read primary key (task_id, user_id),
    constraint fk_task_comment_read_task foreign key (task_id) references task (id) on delete cascade,
    constraint fk_task_comment_read_user foreign key (user_id) references app_user (id) on delete cascade
);
