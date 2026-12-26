"use client";

import { useState, useEffect } from "react";
import { useRouter, useParams } from "next/navigation";
import Link from "next/link";
import Avatar from "@/components/Avatar";
import ConfirmDialog from "@/components/ConfirmDialog";
import FormDialog, { FIELD } from "@/components/FormDialog";
import Sidebar from "@/components/Sidebar";
import {
  deleteStudent,
  errorMessage,
  fetchCurriculumTopics,
  fetchGroups,
  fetchStudentById,
  fetchStudentHomework,
  fetchLessonHistory,
  updateStudent,
  type CurriculumTopic,
  type Group,
  type LessonHistory,
  type Student,
  type StudentHomework,
  type StudentUpdate,
} from "@/lib/api";
import EditStudentDialog from "@/components/students/EditStudentDialog";
import LessonHistoryList from "@/components/students/LessonHistoryList";
import NextTopic from "@/components/students/NextTopic";
import PickDialog from "@/components/students/PickDialog";
import { weeklyTimeText } from "@/components/students/WeeklyTime";
import { useToast } from "@/contexts/ToastContext";
import { runAsync } from "@/lib/async";
import { formatDate } from "@/lib/format";
import { homeworkState } from "@/lib/homework";
import { LEVEL_COLORS } from "@/lib/levels";

export default function StudentDetailPage() {
  const router = useRouter();
  const { id: studentId } = useParams<{ id: string }>();
  const { showToast } = useToast();

  const [student, setStudent] = useState<Student | null>();
  const [history, setHistory] = useState<LessonHistory[]>([]);
  const [groups, setGroups] = useState<Group[]>([]);
  const [curriculumTopics, setCurriculumTopics] = useState<CurriculumTopic[]>([]);
  const [activeTab, setActiveTab] = useState<"overview" | "homework" | "topics" | "history">("overview");
  const [assignedHomework, setAssignedHomework] = useState<StudentHomework[]>([]);
  const [expandedHw, setExpandedHw] = useState<Set<string>>(new Set());
  const [customTopic, setCustomTopic] = useState("");
  const toggleHw = (id: string) =>
    setExpandedHw((previous) => {
      const next = new Set(previous);
      if (!next.delete(id)) next.add(id);
      return next;
    });

  // Modals
  const [showEditModal, setShowEditModal] = useState(false);
  const [showAddTopicModal, setShowAddTopicModal] = useState(false);
  const [showAddCustomTopicModal, setShowAddCustomTopicModal] = useState(false);
  const [showDeleteModal, setShowDeleteModal] = useState(false);

  const loadData = async () => {
    const [profile, entries, assigned, allGroups, topics] = await Promise.all([
      fetchStudentById(studentId),
      fetchLessonHistory({ student_id: studentId }),
      fetchStudentHomework(studentId),
      fetchGroups(),
      fetchCurriculumTopics(),
    ]);
    setStudent(profile);
    setHistory(entries);
    setAssignedHomework(assigned);
    setGroups(allGroups);
    setCurriculumTopics(topics);
  };

  useEffect(() => {
    runAsync(loadData);
  }, [studentId]);

  const saveStudent = async (changes: StudentUpdate) => setStudent(await updateStudent(studentId, changes));

  const saveTopics = (changes: Pick<StudentUpdate, "topics_covered" | "custom_topics">) =>
    saveStudent(changes).catch((error) => showToast(errorMessage(error), "error"));

  const handleDelete = async () => {
    try {
      // The backend also removes the login account, homework (with its files) and lesson assignments
      await deleteStudent(studentId);
      router.push("/students");
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  if (!student) {
    return (
      <div className="flex h-screen w-full overflow-hidden">
        <Sidebar />
        <main className="flex-1 flex items-center justify-center">
          <p className="text-slate-500">{student === undefined ? "Loading…" : "Student not found"}</p>
        </main>
      </div>
    );
  }

  const group = groups.find(({ id }) => id === student.group_id);

  return (
    <div className="flex h-screen w-full overflow-hidden">
      <Sidebar hideProfileMenu />

      <main className="flex-1 flex flex-col h-full overflow-hidden bg-slate-50/50 pb-16 md:pb-20 xl:pb-0">
        {/* Header */}
        <div className="flex-shrink-0 bg-white border-b border-[#e2e8f0] px-3 md:px-6 py-4 md:py-5">
          <div className="max-w-7xl mx-auto">
            <div className="flex items-center gap-3 mb-4 pr-12">
              <button
                onClick={() => router.push("/students")}
                className="p-2 hover:bg-slate-100 rounded-lg transition-colors"
              >
                <span className="material-symbols-outlined text-slate-600">arrow_back</span>
              </button>
              <Avatar initials={student.initials} color={student.color} className="size-12 text-lg" />
              <div className="flex-1 min-w-0">
                <h2 className="text-xl md:text-2xl font-bold text-[#1e293b] truncate">
                  {student.name}
                </h2>
                <div className="flex items-center gap-2 mt-1 flex-wrap">
                  <span
                    className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium border ${LEVEL_COLORS[student.level]}`}
                  >
                    {student.level}
                  </span>
                  <span
                    className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-xs font-medium ${
                      student.status === "ACTIVE"
                        ? "bg-emerald-50 text-emerald-700 border border-emerald-100"
                        : "bg-slate-100 text-slate-600 border border-slate-200"
                    }`}
                  >
                    <span
                      className={`size-1.5 rounded-full ${
                        student.status === "ACTIVE" ? "bg-emerald-500" : "bg-slate-400"
                      }`}
                    ></span>
                    {student.status === "ACTIVE" ? "Active" : "Paused"}
                  </span>
                  {group && (
                    <Link
                      href={`/students/groups/${group.id}`}
                      className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-xs font-medium bg-blue-50 text-blue-700 border border-blue-100 hover:bg-blue-100 transition-colors"
                    >
                      <span className="material-symbols-outlined text-[14px]">groups</span>
                      {group.name}
                    </Link>
                  )}
                </div>
              </div>
              <div className="flex gap-2">
                <button
                  onClick={() => setShowEditModal(true)}
                  className="px-3 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg transition-colors flex items-center gap-1.5"
                >
                  <span className="material-symbols-outlined text-[18px]">edit</span>
                  Edit
                </button>
                <button
                  onClick={() => setShowDeleteModal(true)}
                  className="p-2 text-red-600 hover:bg-red-50 rounded-lg transition-colors"
                >
                  <span className="material-symbols-outlined text-[20px]">delete</span>
                </button>
              </div>
            </div>

            {/* Tabs */}
            <div className="flex gap-1 overflow-x-auto">
              <button
                onClick={() => setActiveTab("overview")}
                className={`px-4 py-2 text-sm font-medium whitespace-nowrap rounded-lg transition-colors ${
                  activeTab === "overview"
                    ? "bg-indigo-600 text-white"
                    : "text-slate-600 hover:bg-slate-100"
                }`}
              >
                Overview
              </button>
              <button
                onClick={() => setActiveTab("homework")}
                className={`px-4 py-2 text-sm font-medium whitespace-nowrap rounded-lg transition-colors ${
                  activeTab === "homework"
                    ? "bg-indigo-600 text-white"
                    : "text-slate-600 hover:bg-slate-100"
                }`}
              >
                Homework ({assignedHomework.length})
              </button>
              <button
                onClick={() => setActiveTab("topics")}
                className={`px-4 py-2 text-sm font-medium whitespace-nowrap rounded-lg transition-colors ${
                  activeTab === "topics"
                    ? "bg-indigo-600 text-white"
                    : "text-slate-600 hover:bg-slate-100"
                }`}
              >
                Topics ({student.topics_covered.length + student.custom_topics.length})
              </button>
              <button
                onClick={() => setActiveTab("history")}
                className={`px-4 py-2 text-sm font-medium whitespace-nowrap rounded-lg transition-colors ${
                  activeTab === "history"
                    ? "bg-indigo-600 text-white"
                    : "text-slate-600 hover:bg-slate-100"
                }`}
              >
                Lesson History ({history.length})
              </button>
            </div>
          </div>
        </div>

        {/* Content */}
        <div className="flex-1 overflow-y-auto p-3 md:p-6">
          <div className="max-w-7xl mx-auto">
            {/* Overview Tab */}
            {activeTab === "overview" && (
              <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
                {/* Group Information */}
                {group && (
                  <div className="lg:col-span-3 bg-gradient-to-r from-blue-50 to-indigo-50 rounded-lg border border-blue-200 p-5">
                    <div className="flex items-center justify-between">
                      <div>
                        <h3 className="text-lg font-bold text-slate-900 mb-2 flex items-center gap-2">
                          <span className="material-symbols-outlined text-blue-600">groups</span>
                          Group Class
                        </h3>
                        <p className="text-sm text-slate-600 mb-3">
                          This student is part of <strong>{group.name}</strong>
                        </p>
                        <div className="flex items-center gap-4">
                          <div className="flex items-center gap-2">
                            <span className="text-xs text-slate-500">Level:</span>
                            <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium border ${LEVEL_COLORS[group.level]}`}>
                              {group.level}
                            </span>
                          </div>
                          {group.recurring_schedule && (
                            <div className="flex items-center gap-2">
                              <span className="text-xs text-slate-500">Schedule:</span>
                              <span className="text-xs font-medium text-slate-700">
                                {weeklyTimeText(group.recurring_schedule)}
                              </span>
                            </div>
                          )}
                        </div>
                      </div>
                      <Link
                        href={`/students/groups/${group.id}`}
                        className="px-4 py-2 bg-blue-600 hover:bg-blue-700 text-white text-sm font-medium rounded-lg transition-colors flex items-center gap-2"
                      >
                        View Group
                        <span className="material-symbols-outlined text-[18px]">arrow_forward</span>
                      </Link>
                    </div>
                  </div>
                )}

                {/* Recurring Schedule for Individual Students */}
                {!group && student.recurring_schedule && (
                  <div className="lg:col-span-3 bg-gradient-to-r from-indigo-50 to-purple-50 rounded-lg border border-indigo-200 p-5">
                    <div className="flex items-center gap-3">
                      <div className="size-12 rounded-full bg-indigo-600 flex items-center justify-center">
                        <span className="material-symbols-outlined text-white text-2xl">event_repeat</span>
                      </div>
                      <div className="flex-1">
                        <h3 className="text-lg font-bold text-slate-900 mb-1">Weekly Lesson Schedule</h3>
                        <p className="text-sm text-slate-600">
                          {weeklyTimeText(student.recurring_schedule)} ({student.recurring_schedule.duration} minutes)
                        </p>
                      </div>
                      <button
                        onClick={() => setShowEditModal(true)}
                        className="px-3 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg transition-colors flex items-center gap-1.5"
                      >
                        <span className="material-symbols-outlined text-[16px]">edit</span>
                        Edit
                      </button>
                    </div>
                  </div>
                )}

                {/* Contact Information */}
                <div className="lg:col-span-2 bg-white rounded-lg border border-slate-200 p-5">
                  <h3 className="text-lg font-bold text-slate-900 mb-4">Contact Information</h3>
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div>
                      <p className="text-xs text-slate-500 mb-1">Email</p>
                      <p className="text-sm text-slate-900">{student.email || "Not provided"}</p>
                    </div>
                    <div>
                      <p className="text-xs text-slate-500 mb-1">Phone</p>
                      <p className="text-sm text-slate-900">{student.phone || "Not provided"}</p>
                    </div>
                  </div>

                  <div className="mt-6 pt-6 border-t border-slate-200">
                    <h4 className="text-sm font-semibold text-slate-700 mb-3">Parent/Guardian Contact</h4>
                    <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                      <div>
                        <p className="text-xs text-slate-500 mb-1">Name</p>
                        <p className="text-sm text-slate-900">{student.parent_name || "Not provided"}</p>
                      </div>
                      <div>
                        <p className="text-xs text-slate-500 mb-1">Email</p>
                        <p className="text-sm text-slate-900">{student.parent_email || "Not provided"}</p>
                      </div>
                      <div>
                        <p className="text-xs text-slate-500 mb-1">Phone</p>
                        <p className="text-sm text-slate-900">{student.parent_phone || "Not provided"}</p>
                      </div>
                    </div>
                  </div>

                  <div className="mt-6 pt-6 border-t border-slate-200">
                    <h4 className="text-sm font-semibold text-slate-700 mb-2">Notes</h4>
                    <p className="text-sm text-slate-600 whitespace-pre-wrap">
                      {student.notes || "No notes yet"}
                    </p>
                  </div>
                </div>

                {/* Quick Stats */}
                <div className="space-y-4">
                  <div className="bg-white rounded-lg border border-slate-200 p-4">
                    <h3 className="text-sm font-semibold text-slate-700 mb-3">Statistics</h3>
                    <div className="space-y-3">
                      <div className="flex items-center justify-between">
                        <span className="text-sm text-slate-600">Total Lessons</span>
                        <span className="text-sm font-bold text-slate-900">
                          {history.length}
                        </span>
                      </div>
                      <div className="flex items-center justify-between">
                        <span className="text-sm text-slate-600">Pending Homework</span>
                        <span className="text-sm font-bold text-amber-600">
                          {assignedHomework.filter((h) => h.status === "PENDING").length}
                        </span>
                      </div>
                      <div className="flex items-center justify-between">
                        <span className="text-sm text-slate-600">Topics Covered</span>
                        <span className="text-sm font-bold text-indigo-600">
                          {student.topics_covered.length + student.custom_topics.length}
                        </span>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            )}

            {/* Homework Tab */}
            {activeTab === "homework" && (
              <div className="space-y-4">
                {/* Teacher-assigned homework from homework page */}
                {assignedHomework.length > 0 && (
                  <div className="bg-white rounded-lg border border-slate-200 p-5">
                    <h3 className="text-lg font-bold text-slate-900 mb-4">Assigned by Teacher</h3>
                    <div className="space-y-2">
                      {assignedHomework.map((hw) => {
                        const state = homeworkState(hw);
                        const isExpanded = expandedHw.has(hw.id);
                        return (
                          <div key={hw.id} className="rounded-lg border border-slate-200 overflow-hidden">
                            {/* Header — always visible */}
                            <button
                              onClick={() => toggleHw(hw.id)}
                              className="w-full flex items-center gap-3 px-4 py-3 text-left hover:bg-slate-50 transition-colors"
                            >
                              <div className={`size-2 rounded-full shrink-0 ${state.dot}`} />
                              <div className="flex-1 min-w-0 flex items-center gap-2 flex-wrap">
                                <p className="text-sm font-semibold text-slate-800">{hw.title}</p>
                                <span className={`text-xs px-2 py-0.5 rounded-full font-medium ${state.badge}`}>{state.label}</span>
                                {hw.grade && <span className="text-xs px-2 py-0.5 rounded-full bg-emerald-100 text-emerald-700 font-bold">{hw.grade}</span>}
                              </div>
                              {hw.due_date && !isExpanded && (
                                <span className="text-xs text-slate-400 shrink-0">Due {formatDate(hw.due_date)}</span>
                              )}
                              <span className={`material-symbols-outlined text-slate-400 text-lg shrink-0 transition-transform duration-200 ${isExpanded ? 'rotate-180' : ''}`}>
                                expand_more
                              </span>
                            </button>

                            {/* Expanded content */}
                            {isExpanded && (
                              <div className="px-4 pb-4 pt-2 border-t border-slate-100 space-y-2">
                                {hw.description && <p className="text-xs text-slate-500">{hw.description}</p>}
                                <div className="flex items-center gap-4 flex-wrap">
                                  {hw.due_date && <span className="text-xs text-slate-400 flex items-center gap-1"><span className="material-symbols-outlined text-sm">calendar_today</span>Due: {formatDate(hw.due_date)}</span>}
                                  {hw.submitted_at && <span className="text-xs text-slate-400 flex items-center gap-1"><span className="material-symbols-outlined text-sm">task_alt</span>Submitted: {formatDate(hw.submitted_at)}</span>}
                                </div>
                                {hw.teacher_files && hw.teacher_files.length > 0 && (
                                  <div className="space-y-1">
                                    <p className="text-xs font-semibold text-slate-400 uppercase tracking-wide">Attached files</p>
                                    {hw.teacher_files.map((f, i) => (
                                      <a key={i} href={f.url} target="_blank" rel="noopener noreferrer"
                                        className="flex items-center gap-2 px-3 py-2 bg-slate-50 rounded-lg border border-slate-200 hover:bg-indigo-50 hover:border-indigo-200 transition-all text-xs group"
                                      >
                                        <span className="material-symbols-outlined text-slate-400 group-hover:text-indigo-500 text-base">description</span>
                                        <span className="text-slate-600 flex-1 truncate font-medium">{f.name}</span>
                                        <span className="material-symbols-outlined text-slate-400 text-sm">download</span>
                                      </a>
                                    ))}
                                  </div>
                                )}
                                {hw.student_files && hw.student_files.length > 0 && (
                                  <div className="space-y-1">
                                    <p className="text-xs font-semibold text-slate-400 uppercase tracking-wide">Student submission</p>
                                    {hw.student_files.map((f, i) => (
                                      <a key={i} href={f.url} target="_blank" rel="noopener noreferrer"
                                        className="flex items-center gap-2 px-3 py-2 bg-blue-50 rounded-lg border border-blue-200 text-xs group hover:bg-blue-100 transition-all"
                                      >
                                        <span className="material-symbols-outlined text-blue-500 text-base">upload_file</span>
                                        <span className="text-blue-700 flex-1 truncate font-medium">{f.name}</span>
                                        <span className="material-symbols-outlined text-blue-400 text-sm">download</span>
                                      </a>
                                    ))}
                                  </div>
                                )}
                                {hw.student_note && (
                                  <div className="px-3 py-2 bg-slate-50 rounded-lg border border-slate-200 text-xs text-slate-600 italic">
                                    <span className="font-semibold not-italic text-slate-500">Note: </span>{hw.student_note}
                                  </div>
                                )}
                              </div>
                            )}
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}

                {assignedHomework.length === 0 && (
                  <div className="bg-white rounded-lg border border-slate-200 p-5">
                    <p className="text-sm text-slate-500 text-center py-8">
                      No homework assigned yet. Assign homework from the Homework page.
                    </p>
                  </div>
                )}
              </div>
            )}

            {/* Topics Tab */}
            {activeTab === "topics" && (
              <div className="space-y-4">
                <NextTopic
                  coveredTopicIds={student.topics_covered}
                  onCovered={(id) => void saveTopics({ topics_covered: [...student.topics_covered, id] })}
                />
                {/* Curriculum Topics */}
                <div className="bg-white rounded-lg border border-slate-200 p-5">
                  <div className="flex items-center justify-between mb-4">
                    <h3 className="text-lg font-bold text-slate-900">Curriculum Topics</h3>
                    <button
                      onClick={() => setShowAddTopicModal(true)}
                      className="px-3 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg transition-colors flex items-center gap-1.5"
                    >
                      <span className="material-symbols-outlined text-[18px]">add</span>
                      Add Topic
                    </button>
                  </div>
                  {student.topics_covered.length === 0 ? (
                    <p className="text-sm text-slate-500 text-center py-8">No topics covered yet</p>
                  ) : (
                    <div className="flex flex-wrap gap-2">
                      {student.topics_covered.map((topicId) => {
                        const topic = curriculumTopics.find((t) => t.id === topicId);
                        return topic ? (
                          <div
                            key={topicId}
                            className="inline-flex items-center gap-2 px-3 py-2 bg-indigo-50 text-indigo-700 border border-indigo-200 rounded-lg text-sm"
                          >
                            <span>{topic.title}</span>
                            <button
                              aria-label={`Remove ${topic.title}`}
                              onClick={() => void saveTopics({ topics_covered: student.topics_covered.filter((id) => id !== topicId) })}
                              className="text-indigo-600 hover:text-indigo-800"
                            >
                              <span className="material-symbols-outlined text-[16px]">close</span>
                            </button>
                          </div>
                        ) : null;
                      })}
                    </div>
                  )}
                </div>

                {/* Custom Topics */}
                <div className="bg-white rounded-lg border border-slate-200 p-5">
                  <div className="flex items-center justify-between mb-4">
                    <h3 className="text-lg font-bold text-slate-900">Custom Topics</h3>
                    <button
                      onClick={() => setShowAddCustomTopicModal(true)}
                      className="px-3 py-2 bg-purple-600 hover:bg-purple-700 text-white text-sm font-medium rounded-lg transition-colors flex items-center gap-1.5"
                    >
                      <span className="material-symbols-outlined text-[18px]">add</span>
                      Add Custom
                    </button>
                  </div>
                  {student.custom_topics.length === 0 ? (
                    <p className="text-sm text-slate-500 text-center py-8">No custom topics yet</p>
                  ) : (
                    <div className="flex flex-wrap gap-2">
                      {student.custom_topics.map((topic, index) => (
                        <div
                          key={index}
                          className="inline-flex items-center gap-2 px-3 py-2 bg-purple-50 text-purple-700 border border-purple-200 rounded-lg text-sm"
                        >
                          <span>{topic}</span>
                          <button
                            aria-label={`Remove ${topic}`}
                            onClick={() => void saveTopics({ custom_topics: student.custom_topics.filter((_, i) => i !== index) })}
                            className="text-purple-600 hover:text-purple-800"
                          >
                            <span className="material-symbols-outlined text-[16px]">close</span>
                          </button>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            )}

            {/* Lesson History Tab */}
            {activeTab === "history" && (
              <div className="bg-white rounded-lg border border-slate-200 p-5">
                <h3 className="text-lg font-bold text-slate-900 mb-4">Lesson History</h3>
                <LessonHistoryList entries={history} />
              </div>
            )}
          </div>
        </div>
      </main>

      {showEditModal && (
        <EditStudentDialog
          student={student}
          groups={groups}
          onClose={() => setShowEditModal(false)}
          onSave={async (changes) => {
            await saveStudent(changes);
            setShowEditModal(false);
          }}
        />
      )}

      {showAddTopicModal && (
        <PickDialog
          title="Add curriculum topics"
          empty="All topics of the curriculum are covered."
          items={curriculumTopics
            .filter((topic) => !student.topics_covered.includes(topic.id))
            .map((topic) => ({ id: topic.id, name: topic.title, detail: topic.level }))}
          onClose={() => setShowAddTopicModal(false)}
          onPick={async (ids) => {
            await saveStudent({ topics_covered: [...student.topics_covered, ...ids] });
            setShowAddTopicModal(false);
          }}
        />
      )}

      {showAddCustomTopicModal && (
        <FormDialog
          title="Add custom topic"
          submitLabel="Add topic"
          onClose={() => setShowAddCustomTopicModal(false)}
          onSubmit={async () => {
            await saveStudent({ custom_topics: [...student.custom_topics, customTopic.trim()] });
            setCustomTopic("");
            setShowAddCustomTopicModal(false);
          }}
        >
          <label className="block">
            Topic
            <input
              required
              value={customTopic}
              maxLength={200}
              onChange={(e) => setCustomTopic(e.target.value)}
              placeholder="e.g., Business English"
              className={FIELD}
            />
          </label>
        </FormDialog>
      )}

      {showDeleteModal && (
        <ConfirmDialog
          title="Delete student?"
          confirmLabel="Delete student"
          onCancel={() => setShowDeleteModal(false)}
          onConfirm={() => void handleDelete()}
        >
          {student.name} is deleted for good, together with the login, homework, lesson history and messages.
        </ConfirmDialog>
      )}
    </div>
  );
}
