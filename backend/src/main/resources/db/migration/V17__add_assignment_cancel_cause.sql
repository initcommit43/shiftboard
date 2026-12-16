-- Why an assignment was cancelled, so that clients no longer guess it from who cancelled and
-- whether there is a reason.
alter table assignment
    add column cancel_cause text,
    add constraint assignment_cancel_cause_check check (cancel_cause in ('WORKER', 'REMOVED', 'SHIFT_CANCELLED'));

-- A removal always comes with a reason, calling off the shift never does.
update assignment
set cancel_cause = case
    when cancelled_by = 'WORKER' then 'WORKER'
    when reason is not null then 'REMOVED'
    else 'SHIFT_CANCELLED'
end
where status = 'CANCELLED';
