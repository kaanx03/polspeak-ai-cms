package com.polspeak.content.lesson.domain;

import com.polspeak.content.lesson.domain.module.Findings;
import com.polspeak.content.lesson.domain.module.LessonModule;
import com.polspeak.content.lesson.domain.module.Markup;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Checks the content of a lesson as a whole. */
final class LessonRules {

  private LessonRules() {}

  /** Refuses badly formed content, and for a published lesson also incomplete content. */
  static void require(
      String title, String description, List<LessonModule> modules, boolean complete) {
    var problems = new ArrayList<ModuleProblem>();
    if (title.isBlank()) {
      problems.add(ModuleProblem.ofLesson("title", "A lesson needs a title."));
    }
    checkText(problems, "title", title);
    checkText(problems, "description", description);
    if (complete && modules.isEmpty()) {
      problems.add(
          ModuleProblem.ofLesson(
              "modules", "A lesson needs at least one module before it can be published."));
    }
    var ids = new HashSet<String>();
    for (int i = 0; i < modules.size(); i++) {
      LessonModule module = modules.get(i);
      var findings = new Findings();
      module.checkDraft(findings);
      if (complete) {
        module.checkComplete(findings);
      }
      var found = new ArrayList<>(findings.list());
      if (module.id() == null || module.id().isBlank()) {
        found.add(new Findings.Finding("id", "the module needs an id"));
      } else if (!ids.add(module.id())) {
        found.add(new Findings.Finding("id", "another module has the same id"));
      }
      int position = i + 1;
      found.stream()
          .distinct()
          .forEach(f ->
              problems.add(
                  new ModuleProblem(position, module.id(), module.type(), f.field(), f.message())));
    }
    if (!problems.isEmpty()) {
      throw new LessonContentException(problems);
    }
  }

  private static void checkText(List<ModuleProblem> problems, String field, String value) {
    if (Markup.isHtml(value) || value.indexOf(0) >= 0) {
      problems.add(ModuleProblem.ofLesson(field, "HTML is not allowed in the " + field + "."));
    }
  }
}
