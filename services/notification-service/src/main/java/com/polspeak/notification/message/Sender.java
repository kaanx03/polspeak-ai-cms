package com.polspeak.notification.message;

/** Which of the two people of a conversation wrote a message. */
public enum Sender {
  TEACHER,
  STUDENT;

  Sender other() {
    return this == TEACHER ? STUDENT : TEACHER;
  }
}
