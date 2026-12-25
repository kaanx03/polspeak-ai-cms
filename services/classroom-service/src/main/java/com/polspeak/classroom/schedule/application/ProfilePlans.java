package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.Attendee;
import com.polspeak.classroom.schedule.domain.LessonPlan;
import com.polspeak.classroom.schedule.domain.LessonSource;
import com.polspeak.classroom.schedule.domain.LessonType;
import com.polspeak.classroom.schedule.domain.Repeat;
import com.polspeak.classroom.schedule.domain.WeeklyRecurrence;
import com.polspeak.classroom.student.domain.Group;
import com.polspeak.classroom.student.domain.GroupRepository;
import com.polspeak.classroom.student.domain.RecurringSchedule;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * The weekly lessons that come from the profiles of students and groups. Such a lesson has the id of
 * its student or group and starts on the day the profile was created.
 */
@Component
class ProfilePlans {

  private final StudentRepository students;
  private final GroupRepository groups;

  ProfilePlans(StudentRepository students, GroupRepository groups) {
    this.students = students;
    this.groups = groups;
  }

  List<LessonPlan> of(List<Student> ownStudents, List<Group> ownGroups) {
    return Stream.concat(
            ownStudents.stream().flatMap(ProfilePlans::ofStudent),
            ownGroups.stream().flatMap(ProfilePlans::ofGroup))
        .toList();
  }

  List<LessonPlan> ofTeacher(UUID ownerId) {
    return of(students.findByOwnerId(ownerId), groups.findByOwnerId(ownerId));
  }

  private static Stream<LessonPlan> ofStudent(Student student) {
    return plan(
        new Attendee(student.getId(), null),
        student.getName(),
        student.getRecurringSchedule(),
        student.getCreatedAt(),
        student.getUpdatedAt());
  }

  private static Stream<LessonPlan> ofGroup(Group group) {
    return plan(
        new Attendee(null, group.getId()),
        group.getName(),
        group.getRecurringSchedule(),
        group.getCreatedAt(),
        group.getUpdatedAt());
  }

  private static Stream<LessonPlan> plan(
      Attendee attendee,
      String title,
      @Nullable RecurringSchedule time,
      Instant createdAt,
      Instant updatedAt) {
    if (time == null) {
      return Stream.empty();
    }
    ZoneId zone = ZoneId.of(time.timeZone());
    LocalDate first =
        LocalDate.ofInstant(createdAt, zone).with(TemporalAdjusters.nextOrSame(time.day()));
    return Stream.of(
        new LessonPlan(
            attendee.id(),
            attendee,
            title,
            null,
            new WeeklyRecurrence(first, time.startTime(), time.endTime(), zone, null),
            LessonType.REGULAR,
            Repeat.WEEKLY,
            LessonSource.PROFILE,
            createdAt,
            updatedAt));
  }
}
