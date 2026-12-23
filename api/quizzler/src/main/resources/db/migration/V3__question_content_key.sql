-- REQ_11: identifies a question by its content, so that a repeated import finds it again.
-- Null for questions stored before this migration; an import does not recognise those.
alter table question add column content_key varchar(64);
alter table question add constraint uq_question_content_key unique (content_key);
