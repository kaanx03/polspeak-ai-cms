# Concept

## Problem

English teachers who prepare their own lessons spend much of their time writing exercises and matching them to a learner's level. The material ends up spread over documents, exercise sites and chat. General AI chatbots write exercises quickly, but the result has no fixed structure, may miss the requested level, and still has to be copied into something a student can use.

## Solution

PolSpeak is a content management system for English lessons at CEFR levels A1–C2. A teacher requests a draft on a topic and level, the system generates and checks it, and the teacher edits, publishes and assigns it. AI only produces drafts; a teacher publishes every lesson.

## Objectives

1. Take a lesson from topic to graded homework in one system.
2. Generate only drafts that pass automatic checks for structure, level and duplication.
3. Implement and measure the core algorithms in the project instead of calling a library for them.
4. Stay usable when a part fails, including the AI provider.

## Users

| User | Needs |
|---|---|
| Teacher | Prepare lessons faster, reuse material, manage students, homework and schedule |
| Student | See assigned lessons and homework, practise, hand in work, get a grade |
| Administrator | Manage accounts |

## Features

- **Lesson CMS:** editor with 19 module types, versions, publishing workflow, curriculum, media library and search.
- **AI generation:** draft lessons, single exercises and simplified texts, with a level check, duplicate detection and a usage budget.
- **Classroom:** students, groups, schedule, lesson assignment, homework and grading.
- **Communication:** notifications and teacher–student messages.

## Risks

| Risk | Response |
|---|---|
| Scope is too large | *Must* requirements are built first; the others can be dropped |
| AI output is wrong or at the wrong level | Automatic checks, then teacher review |
| AI cost or outage | Usage budget, and a fake provider for tests and demos |
| Personal data of students, who may be minors | Invented data only; no student data is sent to the AI provider |

## Open questions

- Which levelled-text data sets have a suitable licence for level estimation? (Step 4)
- How closely does the automatic level estimate match a teacher's judgement? (Step 25)

## Out of scope

Payments, video calls, native mobile apps, interface or target languages other than English, and publishing AI output without a teacher's review.
