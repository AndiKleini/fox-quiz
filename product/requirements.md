# Requirements

Each requirement is described in its own file under [`requirements/`](requirements/).
Which of them are already fulfilled is tracked in [progress.md](progress.md).

## Quiz flow

* [REQ_1 Quiz Journey](requirements/REQ_1_Quiz_Journey.md)
* [REQ_2 Unified Submit/Next Button](requirements/REQ_2_Unified_Submit_Next_Button.md)
* [REQ_3 MultiPick Questions](requirements/REQ_3_MultiPick_Questions.md)
* [REQ_4 Decision Questions](requirements/REQ_4_Decision_Questions.md)

## Trainer views

* [REQ_5 Session Dashboard](requirements/REQ_5_Session_Dashboard.md)
* [REQ_6 Question Answers in Session Dashboard](requirements/REQ_6_Question_Answers_In_Session_Dashboard_obsolete.md) — **obsolete**, kept for the record
* [REQ_7 Find and Navigate to Statistics Session](requirements/REQ_7_Find_And_Navigate_To_Statistics_Session.md)
* [REQ_9 Publish Session to Quizzers](requirements/REQ_9_Publish_Session_To_Quizzers.md) — reached from the session list of REQ_7
* [REQ_8 Trainer Access Control](requirements/REQ_8_Trainer_Access_Control.md) — dependency of REQ_5, REQ_7 and REQ_9
* [REQ_11 Upload Session](requirements/REQ_11_Upload_Session.md) — started from the session list of REQ_7

## Session model

* [REQ_10 Make Session Name Unique](requirements/REQ_10_Make_Session_Name_Unique.md) — constrains the session name introduced by REQ_7

## Quiz integrity

* [REQ_12 Restrict Answer Submission](requirements/REQ_12_Restrict_Answer_Submission.md) — split off from REQ_8

## Deployment

* [REQ_13 Single Origin with nginx](requirements/REQ_13_Single_Origin_With_Nginx.md) — makes the trainer cookie of REQ_8 work on Render

Not yet scheduled: [ideas backlog](requirements/ideas.md).
