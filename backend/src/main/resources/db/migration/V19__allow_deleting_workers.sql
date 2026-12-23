-- Deleting an account keeps the worker's row for the shift history, without anything personal in it
-- (ADR 0017), and removes the login.
alter table worker
    add column deleted_at timestamptz,
    alter column user_account_id drop not null,
    alter column date_of_birth drop not null,
    alter column phone drop not null,
    add constraint worker_personal_data_until_deleted
        check ((deleted_at is null and num_nulls(user_account_id, date_of_birth, phone) = 0)
            or (deleted_at is not null and num_nonnulls(user_account_id, date_of_birth, phone) = 0));

-- Also ends a session that is opened while the account is being deleted.
alter table refresh_token
    drop constraint refresh_token_user_account_id_fkey,
    add constraint refresh_token_user_account_id_fkey
        foreign key (user_account_id) references user_account (id) on delete cascade;
