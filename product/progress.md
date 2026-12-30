# Progress

| Requirement | Status | Note |
|---|---|---|
| [REQ_1 Quiz Journey](requirements/REQ_1_Quiz_Journey.md) | ✅ Done | |
| [REQ_2 Unified Submit/Next Button](requirements/REQ_2_Unified_Submit_Next_Button.md) | ✅ Done | |
| [REQ_3 MultiPick Questions](requirements/REQ_3_MultiPick_Questions.md) | ✅ Done | |
| [REQ_4 Decision Questions](requirements/REQ_4_Decision_Questions.md) | ✅ Done | |
| [REQ_5 Session Dashboard](requirements/REQ_5_Session_Dashboard.md) | ✅ Done | access restriction follows with REQ_8 |
| [REQ_6 Question Answers in Dashboard](requirements/REQ_6_Question_Answers_In_Session_Dashboard_obsolete.md) | 🗑️ Obsolete | kept for the record |
| [REQ_7 Find and Navigate to Session](requirements/REQ_7_Find_And_Navigate_To_Statistics_Session.md) | ✅ Done | access restriction follows with REQ_8 |
| [REQ_8 Trainer Access Control](requirements/REQ_8_Trainer_Access_Control.md) | ✅ Done | no access control in the API or UI yet |
| [REQ_9 Publish Session](requirements/REQ_9_Publish_Session_To_Quizzers.md) | ✅ Done | access restriction follows with REQ_8 |
| [REQ_10 Unique Session Name](requirements/REQ_10_Make_Session_Name_Unique.md) | ✅ Done | |
| [REQ_11 Upload Session](requirements/REQ_11_Upload_Session.md) | ✅ Done | |
| [REQ_12 Restrict Answer Submission](requirements/REQ_12_Restrict_Answer_Submission.md) | ❔ Undecided | repeated answers are still accepted and the session id is still ignored |
| [REQ_13 Single Origin with nginx](requirements/REQ_13_Single_Origin_With_Nginx.md) | ⬜ Open | nginx has no `/api` forwarding, and the UI still calls `localhost:8080` |
