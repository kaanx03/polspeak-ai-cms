# Functional requirements

What users can do with PolSpeak. Qualities such as speed and security are in [non-functional requirements](non-functional-requirements.md), and the situations behind these requirements are in [user journeys](user-journeys.md) and [use cases](use-cases.md).

**Priority:** *Must* is needed to meet a course requirement or the main scenario. *Should* is expected in the final version. *Could* is done if time remains.

**Source:** *Lab n* is a concept number, *Lab products / users / orders / reviews* a proposed module, *Lab D* a deliverable and *Lab E* an evaluation criterion of the microservices lab. *W n* is a workshop of the IT Project, and *IT* its topic and grading. All are explained in [course requirements](../courses/course-requirements.md). *UI* is behaviour that the existing screens expect. *Own target* is set by the project.

**Step** is the step in the [roadmap](../roadmap.md).

**Status:** *Done* is built and tested, *Partly* works with the limits named below the tables, and *Open* is not built or not measured yet.

**Changing a requirement.** Ids are permanent: a new requirement gets the next free id in its group, and a dropped one stays in the table marked *Dropped*, so tests and reports that name an id stay valid.

## Accounts and access

| ID | Requirement | Priority | Source | Step | Status |
|---|---|---|---|---|---|
| FR-01 | User accounts can be created, read, updated and deleted through an API by an administrator. | Must | Lab 1 | 7 | Done |
| FR-02 | A teacher can register. The account becomes active through an invite code or administrator approval. | Must | Lab users, IT | 7 | Done |
| FR-03 | A teacher or student can sign in and out; the session is based on a JWT. | Must | Lab users, UI | 7, 9 | Done |
| FR-04 | Each request is allowed or refused by role (teacher, student, administrator) and by ownership. | Must | Lab users, Lab 8 | 7, 9 | Done |
| FR-05 | A teacher can create a sign-in account for a student. | Must | UI | 12 | Done |
| FR-06 | A user can change their display name and password, and sign out on all devices. | Should | UI | 7 | Done |
| FR-07 | Repeated failed sign-ins pause further attempts for that account and that address, with a message that says when to try again. | Should | Lab 17 | 7 | Done |

## Lessons and curriculum

| ID | Requirement | Priority | Source | Step | Status |
|---|---|---|---|---|---|
| FR-10 | A teacher can create, read, update and delete lessons built from the editor's 19 module types. | Must | Lab products, Lab 2, IT, UI | 8, 13 | Done |
| FR-11 | Lessons can be filtered by level, topic and status. | Must | Lab products | 8 | Done |
| FR-12 | Invalid lesson content is rejected with a message that names the module at fault. | Must | W8 | 8 | Done |
| FR-13 | A lesson moves through draft, published and archived. Students never see drafts or archived lessons. | Must | IT | 8, 16 | Done |
| FR-14 | A teacher can manage curriculum topics per level. | Must | IT, UI | 8 | Done |
| FR-15 | Topics can have prerequisites. A cycle is rejected, and the system suggests the next topic. | Must | IT | 16 | Done |
| FR-16 | Every saved version of a lesson is kept, and two versions can be compared. | Must | IT | 16 | Done |
| FR-17 | Full-text search returns lessons ranked by relevance. | Must | IT | 15 | Done |
| FR-18 | A teacher can reorder the lessons within a level. | Should | UI | 8 | Done |
| FR-19 | A teacher or student can open a lesson in full-screen presentation mode and check answers on screen. | Must | UI | 13 | Done |

## AI content generation

| ID | Requirement | Priority | Source | Step | Status |
|---|---|---|---|---|---|
| FR-20 | A teacher can request a draft lesson by topic, level, exercise mix and an optional note. | Must | IT | 11 | Done |
| FR-21 | Generation runs in the background. The teacher sees its progress and is told when it finishes or fails. | Must | IT, Lab 5 | 10, 11 | Done |
| FR-22 | Generated content is saved only as a draft, marked as AI-made, and never published automatically. | Must | IT | 11 | Done |
| FR-23 | A draft is saved only if it passes the structure checks, for example that every quiz question has exactly one correct option. | Must | IT | 11 | Done |
| FR-24 | The system estimates the CEFR level of generated text and rejects drafts that miss the requested level. | Must | IT | 11 | Done |
| FR-25 | The system detects drafts that nearly duplicate an existing lesson. | Must | IT | 15 | Done |
| FR-26 | Generation uses the teacher's most relevant existing material as context, within a fixed size limit. | Must | IT | 15 | Done |
| FR-27 | Each teacher has a daily AI usage budget. When it is spent, the request is refused with a clear message. | Must | IT | 11 | Done |
| FR-28 | In the editor, a teacher can add an exercise from a text, make one easier or harder, or simplify a text to a level. | Should | IT | 11 | Done |
| FR-29 | The system shows how much of an AI draft remained in the published lesson. | Should | IT | 16 | Done |
| FR-60 | The editor shows the estimated CEFR level of the lesson, for AI drafts and hand-written lessons alike. | Should | IT | 11, 13 | Done |
| FR-61 | A teacher can regenerate one exercise, or start a failed generation again with the same settings. | Should | IT | 11, 13 | Done |
| FR-62 | A teacher can see past generation requests with their status and result, and how much budget is left. | Should | IT | 11, 13 | Done |
| FR-63 | The system suggests curriculum topics that have no lesson yet as subjects for generation. | Could | IT | 16 | Done |
| FR-64 | A teacher can generate practice homework from an existing lesson and review it before assigning it. | Could | IT | 16 | Open |

FR-24 to FR-27, together with FR-15 to FR-17, contain the algorithms that the IT Project assesses. They are described in [algorithms](../architecture/algorithms.md).

## Files

| ID | Requirement | Priority | Source | Step | Status |
|---|---|---|---|---|---|
| FR-30 | A teacher can upload files and use them in lessons and homework. | Must | UI, W8 | 14 | Done |
| FR-31 | Files that are too large or of an unsupported type are rejected with a clear message. | Must | W8 | 14 | Done |
| FR-32 | A teacher can organise files in folders, pin them, move them and preview them. | Should | UI | 14 | Done |
| FR-33 | Before a file is deleted, the teacher is told which lessons use it. | Should | UI | 14 | Done |

## Classroom

This is the counterpart of the lab's order module: assigning corresponds to placing an order, and submission and grading correspond to tracking it.

| ID | Requirement | Priority | Source | Step | Status |
|---|---|---|---|---|---|
| FR-40 | A teacher can manage students and groups. | Must | UI, IT | 12 | Done |
| FR-41 | A teacher can assign a published lesson to a student and withdraw it. The student sees only assigned lessons. | Must | Lab orders, UI | 12 | Done |
| FR-42 | A teacher can assign homework with files, links and a due date. | Must | Lab orders, UI | 12, 14 | Done |
| FR-43 | A student can hand in homework with files and a note, and withdraw it until it is graded. | Must | Lab orders, UI | 12, 14 | Done |
| FR-44 | A teacher can grade homework, and the student sees the status and grade. | Must | Lab orders, UI | 12 | Done |
| FR-45 | A teacher can schedule single and weekly lessons and keep a lesson history. | Should | UI, IT | 12 | Done |
| FR-46 | The schedule warns about overlapping lessons. | Should | IT | 12 | Done |
| FR-47 | A student can rate a finished lesson, and the average appears in the lesson list. | Could | Lab reviews | 12 | Open |
| FR-48 | A teacher can record which curriculum topics and custom topics a student has covered. | Should | UI | 12 | Done |
| FR-49 | The dashboard shows lesson and student counts, recent lessons and the lessons of the next seven days. | Should | UI | 13 | Done |

## Notifications and messages

| ID | Requirement | Priority | Source | Step | Status |
|---|---|---|---|---|---|
| FR-50 | Registering a user produces a notification, stored and printed to the console. | Must | Lab 5 | 10 | Done |
| FR-51 | Assigning, submitting and grading homework, and assigning a lesson, notify the person concerned. | Must | Lab 5 | 10, 12 | Done |
| FR-52 | A user can list notifications and mark them as read. | Should | IT | 10 | Done |
| FR-53 | Notifications appear without reloading the page. | Should | IT | 10 | Done |
| FR-54 | A teacher and a student can exchange messages with attachments and unread counts. | Should | UI, IT | 17 | Done |

## What is missing

- **FR-20 to FR-24, FR-28:** automated tests use the fake AI provider. Real models were tried by hand for whole lessons, not yet for the changes in the editor.
- **FR-47, FR-64:** optional and not built.

## Acceptance criteria for the first usable version

The first usable version is one complete path: **sign in → AI draft → edit → publish → assign → the student opens and solves it.**

It uses FR-03, 04, 05, 10, 12, 19, 20–24, 27, 40 and 41, and the publishing part of FR-13. It runs with the fake AI provider, so the result is repeatable.

**AC-1 Sign in** (FR-03, FR-04)
- Given an active teacher account, when the teacher signs in with the right password, then the dashboard opens.
- Given a wrong password, when the teacher signs in, then access is refused and the message does not reveal whether the e-mail exists.
- Given a signed-in student, when they request a teacher-only function, then they get "403 Forbidden".

**AC-2 Generate a draft** (FR-20 to FR-23)
- Given a teacher and a curriculum topic, when they request a B1 lesson with a text, a quiz and a gap-fill, then the request is accepted at once and progress is shown.
- Given generation has succeeded, when the teacher opens the result, then it is a draft marked as AI-made that contains the three requested module types.

**AC-3 Reject bad output** (FR-23, FR-24)
- Given the generator returns a quiz question with two correct options, when the checks run, then that output is not saved as it stands: it is repaired or generated again.
- Given the output still fails after the last attempt, then no lesson is created and the teacher sees the reason.
- Given a B1 request and a text estimated at C1, when the level check runs, then the text is rejected.

**AC-4 Stay within budget and survive an outage** (FR-27, NFR-05)
- Given a teacher whose daily budget is spent, when they request a draft, then it is refused, the message says when the budget renews, and the AI provider is not called.
- Given the AI provider is down, when a teacher requests a draft, then they are told that generation is delayed or has failed, and they can still edit lessons by hand.

**AC-5 Edit and publish** (FR-10, FR-12, FR-13)
- Given an AI draft, when the teacher changes a question and saves, then the change is there after a reload.
- Given a gap-fill with a blank that has no answer, when the teacher saves, then the save is refused and the message names that module.
- Given a valid draft, when the teacher publishes it, then its status is published.

**AC-6 Assign** (FR-05, FR-40, FR-41)
- Given a published lesson and a student with an account, when the teacher assigns it, then it appears in that student's portal.
- Given a draft lesson, when the teacher tries to assign it, then the assignment is refused.
- Given a lesson that was not assigned to a student, when that student opens its address directly, then the content is not shown.

**AC-7 Solve** (FR-19)
- Given an assigned lesson, when the student answers a quiz question and checks it, then the screen shows whether the answer is correct.
- Answers are checked on screen and not stored. Graded work goes through homework, FR-42 to FR-44.

Through the API, AC-1 to AC-5 are met by Step 11 and AC-6 by Step 12. In the browser, all seven are met by Step 13.
