-- REQ_10: every session has a name, and no two sessions share one.
-- A session without a name was displayed under its public id, so it keeps that as its name.
update quiz_session set name = public_id where name is null;

alter table quiz_session alter column name set not null;
alter table quiz_session add constraint uq_quiz_session_name unique (name);
