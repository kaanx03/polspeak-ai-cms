package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.LearnerAccounts;
import com.polspeak.classroom.student.domain.LoginExistsException;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.classroom.student.events.LearnerDeletedPayload;
import com.polspeak.classroom.student.events.LearnerPayload;
import com.polspeak.common.events.EventPublisher;
import com.polspeak.common.web.ProblemException;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** No transaction is open while user-service is called. */
@Service
public class CreateStudentAccountUseCase {

  private final StudentAccess access;
  private final StudentRepository students;
  private final LearnerAccounts accounts;
  private final EventPublisher events;
  private final TransactionTemplate transaction;
  private final Clock clock;

  CreateStudentAccountUseCase(
      StudentAccess access,
      StudentRepository students,
      LearnerAccounts accounts,
      EventPublisher events,
      PlatformTransactionManager transactions,
      Clock clock) {
    this.access = access;
    this.students = students;
    this.accounts = accounts;
    this.events = events;
    this.transaction = new TransactionTemplate(transactions);
    this.clock = clock;
  }

  public LearnerAccounts.Account create(
      UUID ownerId, UUID studentId, String email, String password) {
    Student student = access.ofTeacher(ownerId, studentId);
    if (student.getUserId() != null) {
      throw new LoginExistsException();
    }
    LearnerAccounts.Account account = request(student, email, password);
    boolean linked =
        Boolean.TRUE.equals(transaction.execute(_ -> link(ownerId, studentId, account.userId())));
    if (!linked) {
      throw new ProblemException(HttpStatus.NOT_FOUND, "This student does not exist.");
    }
    return account;
  }

  private LearnerAccounts.Account request(Student student, String email, String password) {
    try {
      return accounts.create(student.getId(), email, password, student.getName());
    } catch (LearnerAccounts.EmailInUseException e) {
      throw new ProblemException(HttpStatus.CONFLICT, "This e-mail address is already used.");
    } catch (LearnerAccounts.RejectedException e) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "The e-mail or password was not accepted.");
    } catch (LearnerAccounts.UnavailableException e) {
      throw new ProblemException(
          HttpStatus.SERVICE_UNAVAILABLE,
          "The login could not be created. The profile is saved, so you can try again.");
    }
  }

  /** If the student was deleted in the meantime, the new login has to go as well. */
  private boolean link(UUID ownerId, UUID studentId, UUID userId) {
    Optional<Student> found = students.findByIdAndOwnerId(studentId, ownerId);
    if (found.isEmpty()) {
      events.publish(
          "learner.deleted",
          studentId,
          ownerId,
          new LearnerDeletedPayload(studentId, ownerId, userId));
      return false;
    }
    Student student = found.get();
    student.linkLogin(userId, clock.instant());
    events.publish(
        "learner.account-linked",
        studentId,
        ownerId,
        new LearnerPayload(studentId, ownerId, userId, student.getName()));
    return true;
  }
}
