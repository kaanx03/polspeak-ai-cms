package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.ConflictDetector;
import com.polspeak.classroom.schedule.domain.LessonHistoryRepository;
import com.polspeak.classroom.schedule.domain.LessonPlan;
import com.polspeak.classroom.schedule.domain.ScheduledLesson;
import com.polspeak.classroom.schedule.domain.ScheduledLessonRepository;
import com.polspeak.classroom.schedule.domain.WeeklyRecurrence;
import com.polspeak.classroom.student.domain.Group;
import com.polspeak.classroom.student.domain.GroupRepository;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** All lessons of a teacher between two days, with their conflicts. */
@Component
class LessonCalendar {

  private static final int MOST_CONFLICTS = 200;

  private final ScheduledLessonRepository lessons;
  private final LessonHistoryRepository history;
  private final StudentRepository students;
  private final GroupRepository groups;
  private final ProfilePlans profiles;

  LessonCalendar(
      ScheduledLessonRepository lessons,
      LessonHistoryRepository history,
      StudentRepository students,
      GroupRepository groups,
      ProfilePlans profiles) {
    this.lessons = lessons;
    this.history = history;
    this.students = students;
    this.groups = groups;
    this.profiles = profiles;
  }

  private record Dated(LessonPlan plan, WeeklyRecurrence.Slot slot) {}

  private record Completion(UUID lessonId, LocalDate date) {}

  /** Ordered by date and start. */
  List<CalendarLesson> between(UUID ownerId, LocalDate from, LocalDate to) {
    List<Student> ownStudents = students.findByOwnerId(ownerId);
    List<Group> ownGroups = groups.findByOwnerId(ownerId);
    Map<UUID, Student> studentsById =
        ownStudents.stream().collect(Collectors.toMap(Student::getId, Function.identity()));
    Map<UUID, Group> groupsById =
        ownGroups.stream().collect(Collectors.toMap(Group::getId, Function.identity()));

    // One day more on each side: in another time zone a neighbouring date can overlap.
    List<Dated> dated =
        Stream.concat(
                lessons.findByOwnerId(ownerId).stream().map(ScheduledLesson::plan),
                profiles.of(ownStudents, ownGroups).stream())
            .flatMap(
                plan ->
                    plan.times().between(from.minusDays(1), to.plusDays(1)).stream()
                        .map(slot -> new Dated(plan, slot)))
            .sorted(
                Comparator.comparing((Dated d) -> d.slot().date())
                    .thenComparing(d -> d.slot().startsAt())
                    .thenComparing(d -> d.plan().id()))
            .toList();

    Map<Dated, Set<UUID>> conflicts = conflicts(dated);
    Set<Completion> completed =
        history.findByOwnerIdAndDateBetween(ownerId, from, to).stream()
            .filter(entry -> entry.getLessonId() != null)
            .map(entry -> new Completion(entry.getLessonId(), entry.getDate()))
            .collect(Collectors.toSet());

    var result = new ArrayList<CalendarLesson>();
    for (Dated lesson : dated) {
      LocalDate date = lesson.slot().date();
      if (date.isBefore(from) || date.isAfter(to)) {
        continue;
      }
      var attendee = lesson.plan().attendee();
      Student student =
          attendee.studentId() == null ? null : studentsById.get(attendee.studentId());
      Group group = attendee.groupId() == null ? null : groupsById.get(attendee.groupId());
      result.add(
          new CalendarLesson(
              lesson.plan(),
              date,
              student == null ? null : student.getName(),
              group == null ? null : group.getName(),
              group == null ? null : group.getColor(),
              completed.contains(new Completion(lesson.plan().id(), date)),
              conflicts.getOrDefault(lesson, Set.of()).stream().limit(MOST_CONFLICTS).toList()));
    }
    return result;
  }

  private static Map<Dated, Set<UUID>> conflicts(List<Dated> dated) {
    var spans =
        dated.stream()
            .map(d -> new ConflictDetector.Span<>(d, d.slot().startsAt(), d.slot().endsAt()))
            .toList();
    var result = new HashMap<Dated, Set<UUID>>();
    for (var conflict : ConflictDetector.find(spans)) {
      add(result, conflict.first(), conflict.second());
      add(result, conflict.second(), conflict.first());
    }
    return result;
  }

  private static void add(Map<Dated, Set<UUID>> result, Dated lesson, Dated other) {
    if (!lesson.plan().id().equals(other.plan().id())) {
      result.computeIfAbsent(lesson, _ -> new LinkedHashSet<>()).add(other.plan().id());
    }
  }
}
