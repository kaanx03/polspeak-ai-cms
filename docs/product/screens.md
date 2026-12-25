# Screens

The pages that exist in `frontend/`, and what the new features add to them. The wireframes show content and order, not the final look.

## Existing pages

| Page | Address | For | What it offers |
|---|---|---|---|
| Sign-in | `/login` | Everyone | One form. The role decides which page opens next. |
| Dashboard | `/dashboard` | Teacher | Counts of lessons, students and modules, the next seven days, recent lessons |
| Lessons | `/lessons`, `/lessons/[level]` | Teacher | Six levels, and a list per level that can be reordered by dragging |
| Lesson editor | `/lessons/[level]/[id]/edit` | Teacher | 19 module types, library files, topic, publishing, sharing with students |
| Presentation | `/lessons/[level]/[id]/present` | Teacher, student | Full-screen lesson with answers checked on screen |
| Curriculum | `/curriculum` | Teacher | Topics per level in seven categories: grammar, vocabulary, speaking, listening, reading, writing, culture |
| Library | `/library` | Teacher | Folders, upload by dragging, pinning, moving, previews, search by name |
| Students | `/students`, `/students/[id]` | Teacher | Profiles, login, status, contacts, weekly time, topics covered, homework, lesson history |
| Groups | `/students/groups/[id]` | Teacher | Members, weekly time, notes |
| Schedule | `/schedule` | Teacher | Week view, single and weekly lessons; regular, trial or makeup; mark as completed |
| Homework | `/teacher/homework` | Teacher | Assign, edit, filter by student, view submissions, grade |
| Messages | `/messages` | Teacher | One conversation per student with files and voice messages, clear a conversation |
| Settings | `/settings` | Teacher | Name, password, sign out on all devices |
| Student portal | `/student`, `/student/homework/[id]` | Student | Homework, assigned lessons, messages, password |

### Module types

| Kind | Types | AI can write it |
|---|---|---|
| Structure and text | section, text | Yes |
| Exercises | fill in the blank, inline choice, quiz, true or false, matching, vocabulary | Yes |
| Exercises with pictures | image choice | No |
| Media | image, audio, PDF, YouTube | No |
| Embedded pages | link, Wordwall, Miro, Quizlet, Genially, Baamboozle | No |

Types with pictures, files or links are never generated, because a model would invent addresses that do not exist.

## New parts

| Part | Where | Requirements |
|---|---|---|
| Generate with AI | Dialog on the lesson list and the dashboard | FR-20, FR-21, FR-27 |
| Generation list | Panel on the lesson list | FR-61, FR-62 |
| AI actions and estimated level | Lesson editor | FR-28, FR-60, FR-61 |
| Version history | Side panel in the editor | FR-16, FR-29 |
| Archive | Lesson list and editor | FR-13 |
| Search | Lesson list and library | FR-17 |
| Prerequisites and next topic | Curriculum and student profile | FR-15, FR-63 |
| Notifications | Bell in the navigation, for teachers and students | FR-50 to FR-53 |
| Overlap warning | Schedule | FR-46 |
| Rating | End of a lesson in the student view | FR-47 |

### Generate with AI

```
┌─ Generate a lesson ───────────────────────────────┐
│ Level   [ B1 ▾ ]      Topic  [ Present perfect ▾ ]│
│ Length  ( ) short  (•) normal  ( ) long           │
│ Include [x] text  [x] quiz  [x] gap-fill          │
│         [ ] matching  [ ] true/false  [ ] ...     │
│ Note    [ Use a travel theme                    ] │
│                                                   │
│ Budget left today: 80%       [Cancel] [Generate]  │
└───────────────────────────────────────────────────┘
```

A reminder under the note says not to enter names or contact details of students.

### Generation list

```
Present perfect, B1    Checking level…      ███████░░░
Food vocabulary, A2    Ready                [Open draft]
Conditionals, C1       Failed: too easy     [Try again]
```

### AI actions in the editor

```
┌─ Quiz ─────────────────────── estimated level B1 ─┐
│ She ___ in Rome since 2019.                       │
│ ( ) lives   (•) has lived   ( ) is living         │
│                      [Easier] [Harder] [New one]  │
└───────────────────────────────────────────────────┘
┌─ Suggestion ──────────────────────────────────────┐
│ I ___ my homework already.                        │
│ (•) have done   ( ) did   ( ) do                  │
│                              [Discard] [Use this] │
└───────────────────────────────────────────────────┘
```

### Version history

```
Versions                     Version 3 compared with 1
● 3  today 18:20             Quiz, question 2
○ 2  today 17:55             - Tom has went home.
○ 1  AI draft                + Tom has gone home.
73% of the AI draft kept
```

### Notifications

```
🔔 2
┌───────────────────────────────────────┐
│ ● Your draft "Present perfect" is     │
│   ready                        1 min  │
│ ● New homework submission      2 h    │
│   Lesson assigned              1 day  │
│                    [Mark all as read] │
└───────────────────────────────────────┘
```

## Rules for every page

- A page shows a loading state, an empty state that says what to do first, and an error with a way to retry.
- Error messages are written for the reader and never show technical details.
- Menu items whose backend does not exist yet are hidden.
- Pages work with a keyboard and on a phone. Only the editor is designed for larger screens first.
