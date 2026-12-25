package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.api.model.HomeworkFileDto;
import com.polspeak.classroom.api.model.HomeworkLinkDto;
import com.polspeak.classroom.homework.domain.Attachment;
import com.polspeak.classroom.homework.domain.Link;
import java.util.List;

/** Reads the files and links of a request. */
final class Attachments {

  private Attachments() {}

  static List<Attachment> files(List<HomeworkFileDto> sent) {
    return sent.stream().map(f -> new Attachment(f.getName(), f.getUrl())).toList();
  }

  static List<Link> links(List<HomeworkLinkDto> sent) {
    return sent.stream().map(l -> new Link(l.getLabel(), l.getUrl())).toList();
  }
}
