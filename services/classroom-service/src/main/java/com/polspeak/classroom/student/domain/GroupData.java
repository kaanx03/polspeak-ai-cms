package com.polspeak.classroom.student.domain;

/** Data of another area that belongs to one group and goes when the group is deleted. */
public interface GroupData {

  /** Called while the members are still in the group. */
  void eraseGroup(Group group);
}
