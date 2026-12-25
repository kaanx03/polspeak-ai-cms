# User journeys

How people move through PolSpeak from a goal to a result. Each journey is made of [use cases](use-cases.md) (UC), and the screens are described in [screens](screens.md).

**State** in the tables: *Screen exists* means the page is built and waits for a backend. *New* means that both the page and the backend still have to be built.

## Who uses the system

| Person | Situation | Wants |
|---|---|---|
| **Teacher** | Works alone, has individual students and small groups at several levels, prepares lessons in the evening | Good lessons in less time, one place for everything |
| **Student** | Has one or two lessons a week and does homework on a phone or laptop, sometimes a minor | To see what to do, practise, and know the result |
| **Administrator** | Runs the installation | Correct accounts, no abuse, costs under control |

## J1: Prepare a lesson with AI

**Goal:** the teacher has a finished B1 lesson on the present perfect for tomorrow.

| # | The teacher | The system | State | UC |
|---|---|---|---|---|
| 1 | Opens a level and chooses "Generate with AI" | Shows a form for topic, level, exercise types, length and a note, and the budget that is left | New | UC-10 |
| 2 | Sends the form | Accepts it at once, and shows progress while the teacher goes on working | New | UC-10 |
| 3 | Does something else | Writes the lesson, checks structure, level and similarity, and repairs or repeats if a check fails | New | UC-10 |
| 4 | Gets the notification "Your draft is ready" | Opens the draft, marked as AI-made, with its estimated level | New | UC-10, UC-30 |
| 5 | Finds one exercise too hard and asks for an easier one | Replaces only that exercise | New | UC-11 |
| 6 | Changes some sentences by hand | Saves a new version | Screen exists, versions are new | UC-02, UC-05 |
| 7 | Publishes | Checks that the lesson is complete and publishes it | Screen exists | UC-03 |
| 8 | Assigns it to a student | The student gets access and a notification | Screen exists, notification is new | UC-21 |

**What can go wrong:** the budget is spent, the provider is down, or no attempt passes the checks. In each case the teacher learns the reason and can still write the lesson by hand (J2).

## J2: Prepare a lesson by hand

**Goal:** the teacher builds a lesson around their own material.

| # | The teacher | The system | State | UC |
|---|---|---|---|---|
| 1 | Uploads a PDF and an audio file to the library and puts them in a folder | Stores the files and shows previews | Screen exists | UC-07 |
| 2 | Creates a lesson at a level and links it to a curriculum topic | Creates an empty draft | Screen exists | UC-01 |
| 3 | Adds modules, drags files in and reorders them | Shows the lesson as it is built | Screen exists | UC-02 |
| 4 | Pastes a text and asks for an exercise from it | Suggests an exercise that the teacher accepts or discards | New | UC-11 |
| 5 | Saves with an unfinished gap-fill | Refuses, and names the module at fault | Screen exists, precise message is new | UC-02 |
| 6 | Fixes it, then previews in presentation mode | Shows the lesson as the student will see it | Screen exists | UC-04 |
| 7 | Publishes | Publishes the lesson | Screen exists | UC-03 |

## J3: Teach a lesson

**Goal:** the teacher runs today's lesson and keeps a record.

| # | The teacher | The system | State | UC |
|---|---|---|---|---|
| 1 | Opens the dashboard | Shows today's and the coming lessons | Screen exists | UC-25 |
| 2 | Opens the lesson in presentation mode and shares the screen | Shows one full-screen lesson without menus | Screen exists | UC-04 |
| 3 | Solves exercises together with the student | Marks answers right or wrong on screen | Screen exists | UC-04 |
| 4 | Marks the appointment as completed | Adds it to the lesson history | Screen exists | UC-24 |
| 5 | Marks the topic as covered | Suggests the next topic from the curriculum | Screen exists, suggestion is new | UC-20, UC-06 |

## J4: Homework from start to grade

**Goal:** the student practises, and the teacher sees and grades the result.

| # | Who | Does | The system | State | UC |
|---|---|---|---|---|---|
| 1 | Teacher | Assigns homework with instructions, files, links and a due date | Notifies the student | Screen exists, notification is new | UC-22 |
| 2 | Student | Opens the homework | Shows instructions, files, links and the due date | Screen exists | UC-23 |
| 3 | Student | Has not handed in, and the due date is close | Sends a reminder | New | UC-22 |
| 4 | Student | Hands in files and a note | Sets the status to submitted and notifies the teacher | Screen exists, notification is new | UC-23 |
| 5 | Student | Notices a wrong file | Lets the student withdraw it until it is graded | Screen exists | UC-23 |
| 6 | Teacher | Opens the submission and grades it | Sets the status to graded and notifies the student | Screen exists, notification is new | UC-22 |
| 7 | Student | Asks about the grade in a message | Delivers it at once | Screen exists, live delivery is new | UC-31 |

## J5: Welcome a new student

**Goal:** a new student can sign in and see their first lesson.

| # | The teacher | The system | State | UC |
|---|---|---|---|---|
| 1 | Adds a student with a name, level and optional contact details | Creates the student profile | Screen exists | UC-20 |
| 2 | Enters an e-mail and a first password | Creates the login, or says that the e-mail is already used | Screen exists | UC-20 |
| 3 | Adds the student to a group or sets a weekly time | Plans the lessons and warns if two overlap | Screen exists, warning is new | UC-24 |
| 4 | Assigns a published lesson | Gives access | Screen exists | UC-21 |
| 5 | Passes on the login | The student signs in and sees the lesson | Screen exists | UC-40 |

## J6: A student's week

**Goal:** the student knows what to do and does it.

| # | The student | The system | State | UC |
|---|---|---|---|---|
| 1 | Signs in on a phone | Opens the student portal, never the teacher's pages | Screen exists | UC-40 |
| 2 | Looks at new notifications | Lists what has changed | New | UC-30 |
| 3 | Opens an assigned lesson and practises | Checks answers on screen; nothing is graded or stored | Screen exists | UC-04 |
| 4 | Hands in homework | See J4 | Screen exists | UC-23 |
| 5 | Rates the finished lesson | Adds the rating to the lesson's average | New, optional | UC-26 |

## J7: Run the installation

**Goal:** only the right people have accounts, and AI costs stay within limits.

| # | The administrator | The system | State | UC |
|---|---|---|---|---|
| 1 | Hands out an invite code, or approves a registration | Activates the teacher's account | New, through the API | UC-41 |
| 2 | Changes or closes an account | Applies it, and ends open sessions | New, through the API | UC-41 |
| 3 | Reviews AI usage and changes the daily budget | Applies the new limit | New, through configuration | UC-41 |

Administrator work has no screens. It is done through the API and configuration.
