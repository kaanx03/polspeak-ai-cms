# Use cases

What each kind of user can do, step by step for the cases that have rules worth writing down. [User journeys](user-journeys.md) show how the cases follow each other, and [functional requirements](functional-requirements.md) (FR) give each rule an id and a priority.

## Overview

| ID | Use case | Actor | Requirements |
|---|---|---|---|
| **Lessons** | | | |
| UC-01 | Create a lesson | Teacher | FR-10 |
| [UC-02](#uc-02-edit-a-lesson) | Edit a lesson | Teacher | FR-10, FR-12, FR-18 |
| [UC-03](#uc-03-publish-or-archive-a-lesson) | Publish or archive a lesson | Teacher | FR-13 |
| UC-04 | Present or solve a lesson | Teacher, student | FR-19 |
| UC-05 | Compare two versions of a lesson | Teacher | FR-16, FR-29 |
| UC-06 | Organise the curriculum and its prerequisites | Teacher | FR-14, FR-15 |
| UC-07 | Manage files in the library | Teacher | FR-30 to FR-33 |
| UC-08 | Search lessons | Teacher | FR-11, FR-17 |
| **AI** | | | |
| [UC-10](#uc-10-generate-a-lesson) | Generate a lesson | Teacher | FR-20 to FR-27 |
| [UC-11](#uc-11-get-ai-help-in-the-editor) | Get AI help in the editor | Teacher | FR-28, FR-60, FR-61 |
| UC-12 | Review generation requests and budget | Teacher | FR-27, FR-62 |
| UC-13 | Generate practice homework from a lesson | Teacher | FR-64 |
| **Classroom** | | | |
| [UC-20](#uc-20-manage-a-student) | Manage a student | Teacher | FR-05, FR-40, FR-48 |
| [UC-21](#uc-21-assign-a-lesson) | Assign a lesson | Teacher | FR-41 |
| [UC-22](#uc-22-assign-and-grade-homework) | Assign and grade homework | Teacher | FR-42, FR-44 |
| [UC-23](#uc-23-hand-in-homework) | Hand in homework | Student | FR-43 |
| UC-24 | Plan lessons in the schedule | Teacher | FR-45, FR-46 |
| UC-25 | See the dashboard | Teacher | FR-49 |
| UC-26 | Rate a lesson | Student | FR-47 |
| **Communication** | | | |
| UC-30 | Read notifications | Teacher, student | FR-50 to FR-53 |
| UC-31 | Exchange messages | Teacher, student | FR-54 |
| **Accounts** | | | |
| [UC-40](#uc-40-sign-in) | Sign in, sign out, change the password | Everyone | FR-03, FR-06, FR-07 |
| UC-41 | Manage accounts | Administrator | FR-01, FR-02 |

## UC-02: Edit a lesson

**Starts when** the teacher opens one of their own lessons.

1. The teacher adds, changes, reorders or removes modules.
2. The teacher saves.
3. The system checks the content and stores it as a new version.

**Other paths**

- *The content is invalid.* Nothing is saved, and the message names the module and the problem.
- *The lesson was changed in another window.* Saving is refused, so the newer version is not overwritten. The teacher can reload.
- *The lesson is published.* It stays published, and students see the new version.

## UC-03: Publish or archive a lesson

**Starts when** the teacher has a draft.

1. The teacher chooses "Publish".
2. The system checks that every module is complete.
3. The lesson becomes published and can be assigned.

**Other paths**

- *A module is incomplete.* The lesson stays a draft, and the message names the module.
- *The teacher unpublishes a lesson that is assigned.* The system says how many students lose access and asks for confirmation.
- *The teacher archives a lesson.* It leaves the lists and the search, and students no longer see it.

## UC-10: Generate a lesson

**Starts when** the teacher has a topic and a level in mind and budget left.

1. The teacher chooses the topic, level, exercise types and length, and may add a note.
2. The system accepts the request, and the teacher can go on working.
3. The system collects the topic and the teacher's most similar lessons as context.
4. The AI provider writes a draft.
5. The system checks structure, level and similarity to existing lessons.
6. The draft is saved, marked as AI-made, and the teacher is notified.

**Other paths**

- *The budget is spent.* The request is refused before the provider is called, and the message says when the budget renews.
- *A check fails.* The system first repairs what it safely can, then asks the provider again with the reason. After the last attempt the request fails, and the teacher sees why.
- *The provider is down.* The request waits and is tried again. After a time limit it fails, and the teacher is told.
- *Similar lessons cannot be loaded.* Generation continues without them.
- *The teacher starts a failed request again.* It becomes a new request with the same settings.

**Always true:** a generated lesson is a draft, a teacher publishes it, and no student data is sent to the provider.

## UC-11: Get AI help in the editor

**Starts when** the teacher selects a text or an exercise in the editor.

1. The teacher chooses an action: exercise from this text, easier, harder, simplify to a level, or generate this exercise again.
2. The teacher waits a few seconds while the editor stays open.
3. The system shows the result next to the original.
4. The teacher accepts or discards it.

**Other paths**

- *The result fails its checks or takes too long.* The original stays as it was, and the teacher can try again.
- *The budget is spent.* The action is refused with the renewal time.

## UC-20: Manage a student

**Starts when** the teacher adds a student.

1. The teacher enters a name and level. Contact details, notes and a group are optional.
2. The teacher may enter an e-mail and a first password to create a login.
3. The system creates the profile and the login.

**Other paths**

- *The e-mail is already used.* The profile is kept, no login is created, and the teacher can try another address.
- *The teacher pauses the student.* The profile stays, and is marked as paused.
- *The teacher deletes the student.* After a confirmation, the profile disappears at once. The login, homework, messages and files follow within seconds.

## UC-21: Assign a lesson

**Starts when** the teacher has a published lesson and a student.

1. The teacher selects the student.
2. The system checks that the lesson is published and belongs to the teacher.
3. The student gets access and a notification.

**Other paths**

- *The lesson is a draft or archived.* The assignment is refused.
- *It is already assigned.* Nothing changes, and no second notification is sent.
- *The teacher withdraws it.* The student loses access.
- *The lesson is archived or deleted later.* The assignment is marked as no longer available.

## UC-22: Assign and grade homework

**Starts when** the teacher chooses a student.

1. The teacher enters a title, instructions, files, links and a due date.
2. The student sees the homework and gets a notification.
3. A student who has not handed in gets a reminder before the due date.
4. When a student hands in, the teacher is notified, opens the files and enters a grade.
5. The student is notified and sees the grade.

**Other paths**

- *The due date passes.* The homework is marked as late and can still be handed in.
- *The teacher deletes the homework.* The submission and its files are deleted as well.

## UC-23: Hand in homework

**Starts when** the student opens a homework that is not graded.

1. The student adds files and a note, and hands in.
2. The status becomes submitted, and the teacher is notified.

**Other paths**

- *A file is too large or of a type that is not allowed.* It is refused, and the message names the limit.
- *The student notices a mistake.* They can withdraw or change the submission until it is graded.
- *The homework belongs to someone else.* Access is refused.

## UC-40: Sign in

**Starts when** someone opens PolSpeak without a session.

1. The person enters e-mail and password. Teachers and students use the same page.
2. The system opens the dashboard for a teacher and the portal for a student.

**Other paths**

- *The e-mail or password is wrong.* The message is the same in both cases, so it does not reveal which accounts exist.
- *There are too many failed attempts.* Further attempts are paused, and the message says for how long.
- *The person signs out on all devices.* Every open session ends at once.
