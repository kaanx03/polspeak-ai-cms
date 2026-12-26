# Domain model

The terms PolSpeak uses, the main objects in each service, and how their state changes. Code, contracts and documents use the same words.

## Terms

| Term | Meaning | Not to be confused with |
|---|---|---|
| **Lesson** | Teaching material made of modules | Scheduled lesson |
| **Module** | One block of a lesson, such as a text or a quiz | |
| **Scheduled lesson** | An appointment on a date with a student or group | Lesson |
| **Curriculum topic** | A subject to teach at one level, such as "Present perfect" | |
| **User** | A login with a role: teacher, student or administrator | Student |
| **Student** | A learner's profile: level, group, contacts, notes. May or may not have a login. | User |
| **Assignment** | Gives one student access to one lesson | Homework |
| **Homework** | A task with a due date that is handed in and graded | Assignment |
| **Generation job** | One request to the AI and everything that happened to it | |
| **Owner** | The teacher an object belongs to | |

Events and the internal API call the profile a *learner* (`learner.deleted`), so that it cannot be mistaken for a user with the role student.

## Who owns which data

| Service | Schema | Main objects |
|---|---|---|
| user | `users` | User, InviteCode |
| content | `content` | CurriculumTopic, Lesson, LessonVersion, MediaFile, Folder, LessonAccess |
| classroom | `classroom` | Student, Group, ScheduledLesson, LessonHistoryEntry, LessonAssignment, Homework |
| notification | `notification` | Notification, Message |
| ai | `ai` | GenerationJob, GenerationAttempt, UsageRecord |

A service refers to another service's objects only by id. When it needs some of that data all the time, it keeps a small copy that is updated by events. `LessonAccess` in content-service is such a copy: it answers "may this student open this lesson?" without asking classroom-service.

Every object of a teacher carries an `owner_id`.

## Content

```mermaid
erDiagram
  CURRICULUM_TOPIC ||--o{ LESSON : "covered by"
  CURRICULUM_TOPIC }o--o{ CURRICULUM_TOPIC : "requires"
  LESSON ||--|{ LESSON_VERSION : "has"
  LESSON ||--o{ LESSON_ACCESS : "opened by"
  LESSON }o--o{ MEDIA_FILE : "uses"
  FOLDER ||--o{ MEDIA_FILE : "contains"
```

- A **version** is never changed. Saving creates a new one.
- **Modules** are stored together as one JSON document in the lesson and in each version, because they are always read and written together. Each of the 19 types has its own validation rules.
- **Origin** is `MANUAL` or `AI`. The first version of an AI lesson stays available, so the edit ratio can be calculated.

```mermaid
stateDiagram-v2
  [*] --> DRAFT
  DRAFT --> PUBLISHED : publish, all modules complete
  PUBLISHED --> DRAFT : unpublish
  PUBLISHED --> ARCHIVED : archive
  DRAFT --> ARCHIVED : archive
  ARCHIVED --> DRAFT : restore
```

## Classroom

```mermaid
erDiagram
  GROUP |o--o{ STUDENT : "has members"
  STUDENT ||--o{ LESSON_ASSIGNMENT : "receives"
  STUDENT ||--o{ HOMEWORK : "receives"
  STUDENT |o--o{ SCHEDULED_LESSON : "attends"
  GROUP |o--o{ SCHEDULED_LESSON : "attends"
  SCHEDULED_LESSON ||--o| LESSON_HISTORY_ENTRY : "becomes"
```

- A scheduled lesson belongs to one student or one group, never both.
- Deleting a group keeps its students.
- An assignment whose lesson was archived or deleted is marked as unavailable.

```mermaid
stateDiagram-v2
  [*] --> PENDING
  PENDING --> SUBMITTED : student hands in
  SUBMITTED --> PENDING : student withdraws
  SUBMITTED --> GRADED : teacher grades
  GRADED --> GRADED : teacher corrects the grade
```

*Late* is not a state. It is calculated from the due date.

## AI

```mermaid
stateDiagram-v2
  [*] --> REQUESTED
  REQUESTED --> RUNNING : a worker takes it
  RUNNING --> RUNNING : a check failed, next attempt
  RUNNING --> COMPLETED : all checks passed
  RUNNING --> DEFERRED : provider or content-service unavailable
  DEFERRED --> RUNNING : tried again
  RUNNING --> FAILED : no attempts left
  DEFERRED --> FAILED : waited too long
```

A job records its settings, attempts, check results, model, tokens and cost. When content-service has saved the draft, the job also holds the id of the lesson.

## Communication

- A teacher and a student share exactly one conversation. It is the list of their messages and has no object of its own.
- The sender of a message comes from the session, never from the request.
- A notification belongs to one user, has a type and a link target, and is read or unread.
