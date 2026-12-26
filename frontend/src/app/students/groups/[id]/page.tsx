"use client";

import { useState, useEffect } from "react";
import { useRouter, useParams } from "next/navigation";
import Sidebar from "@/components/Sidebar";
import Avatar from "@/components/Avatar";
import ConfirmDialog from "@/components/ConfirmDialog";
import GroupDialog from "@/components/students/GroupDialog";
import LessonHistoryList from "@/components/students/LessonHistoryList";
import PickDialog from "@/components/students/PickDialog";
import { weeklyTimeText } from "@/components/students/WeeklyTime";
import { useToast } from "@/contexts/ToastContext";
import {
  deleteGroup,
  errorMessage,
  fetchGroupById,
  fetchLessonHistory,
  fetchStudents,
  removeStudentFromGroup,
  updateGroup,
  updateStudent,
  type Group,
  type LessonHistory,
  type Student,
} from "@/lib/api";
import { runAsync } from "@/lib/async";
import { LEVEL_COLORS, LEVEL_LABELS } from "@/lib/levels";

export default function GroupDetailPage() {
  const router = useRouter();
  const { id: groupId } = useParams<{ id: string }>();
  const { showToast } = useToast();

  const [group, setGroup] = useState<Group | null>();
  const [history, setHistory] = useState<LessonHistory[]>([]);
  const [allStudents, setAllStudents] = useState<Student[]>([]);
  const [showEditModal, setShowEditModal] = useState(false);
  const [showAddStudentModal, setShowAddStudentModal] = useState(false);
  const [showDeleteModal, setShowDeleteModal] = useState(false);

  const loadData = async () => {
    const [loaded, students, entries] = await Promise.all([
      fetchGroupById(groupId),
      fetchStudents(),
      fetchLessonHistory({ group_id: groupId }),
    ]);
    setGroup(loaded);
    setAllStudents(students);
    setHistory(entries);
  };

  useEffect(() => {
    runAsync(loadData);
  }, [groupId]);

  const handleRemoveStudent = async (studentId: string) => {
    try {
      await removeStudentFromGroup(studentId);

      // Reload data
      await loadData();
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  const handleDeleteGroup = async () => {
    try {
      await deleteGroup(groupId);
      router.push("/students");
    } catch (error) {
      showToast(errorMessage(error), "error");
    }
  };

  if (!group) {
    return (
      <div className="flex h-screen w-full overflow-hidden">
        <Sidebar />
        <main className="flex-1 flex items-center justify-center">
          <p className="text-slate-500">{group === undefined ? "Loading…" : "Group not found"}</p>
        </main>
      </div>
    );
  }

  const students = allStudents.filter((student) => student.group_id === groupId);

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
              <div
                style={{ backgroundColor: group.color }}
                className="hidden sm:flex size-12 rounded-full items-center justify-center text-white flex-shrink-0"
              >
                <span className="material-symbols-outlined text-2xl">groups</span>
              </div>
              <div className="flex-1 min-w-0">
                <h2 className="text-xl md:text-2xl font-bold text-[#1e293b] truncate">
                  {group.name}
                </h2>
                <div className="flex items-center gap-2 mt-1 flex-wrap">
                  <span
                    className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium border ${LEVEL_COLORS[group.level]}`}
                  >
                    {LEVEL_LABELS[group.level]}
                  </span>
                  <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-xs font-medium bg-blue-50 text-blue-700 border border-blue-100">
                    <span className="material-symbols-outlined text-[14px]">person</span>
                    {students.length} {students.length === 1 ? "student" : "students"}
                  </span>
                </div>
              </div>
              <div className="flex gap-2">
                <button
                  onClick={() => setShowEditModal(true)}
                  aria-label="Edit"
                  className="px-3 py-2 bg-blue-600 hover:bg-blue-700 text-white text-sm font-medium rounded-lg transition-colors flex items-center gap-1.5"
                >
                  <span className="material-symbols-outlined text-[18px]">edit</span>
                  <span className="hidden sm:inline">Edit</span>
                </button>
                <button
                  aria-label="Delete group"
                  onClick={() => setShowDeleteModal(true)}
                  className="p-2 text-red-600 hover:bg-red-50 rounded-lg transition-colors"
                >
                  <span className="material-symbols-outlined text-[20px]">delete</span>
                </button>
              </div>
            </div>
          </div>
        </div>

        {/* Content */}
        <div className="flex-1 overflow-y-auto p-3 md:p-6">
          <div className="max-w-7xl mx-auto">
            <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
              {/* Students List */}
              <div className="lg:col-span-2">
                <div className="bg-white rounded-lg border border-slate-200 p-5">
                  <div className="flex items-center justify-between mb-4">
                    <h3 className="text-lg font-bold text-slate-900">Students in Group</h3>
                    <button
                      onClick={() => setShowAddStudentModal(true)}
                      className="px-3 py-2 bg-blue-600 hover:bg-blue-700 text-white text-sm font-medium rounded-lg transition-colors flex items-center gap-1.5"
                    >
                      <span className="material-symbols-outlined text-[18px]">person_add</span>
                      Add Student
                    </button>
                  </div>

                  {students.length === 0 ? (
                    <div className="text-center py-12">
                      <div className="size-16 rounded-full bg-blue-100 flex items-center justify-center mx-auto mb-4">
                        <span className="material-symbols-outlined text-3xl text-blue-600">
                          group_off
                        </span>
                      </div>
                      <h4 className="text-sm font-semibold text-slate-900 mb-2">
                        No students in this group yet
                      </h4>
                      <p className="text-sm text-slate-500 mb-4">
                        Add students to start organizing group lessons
                      </p>
                      <button
                        onClick={() => setShowAddStudentModal(true)}
                        className="px-4 py-2 bg-blue-600 hover:bg-blue-700 text-white text-sm font-medium rounded-lg transition-colors"
                      >
                        Add First Student
                      </button>
                    </div>
                  ) : (
                    <div className="space-y-2">
                      {students.map((student) => (
                        <div
                          key={student.id}
                          className="flex items-center justify-between p-3 bg-slate-50 rounded-lg hover:bg-slate-100 transition-colors"
                        >
                          <div className="flex items-center gap-3 flex-1 min-w-0">
                            <Avatar initials={student.initials} color={student.color} />
                            <div className="flex-1 min-w-0">
                              <h4 className="text-sm font-semibold text-slate-900 truncate">
                                {student.name}
                              </h4>
                              <div className="flex items-center gap-2 mt-0.5">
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
                              </div>
                            </div>
                          </div>
                          <div className="flex gap-2">
                            <button
                              onClick={() => router.push(`/students/${student.id}`)}
                              className="p-2 text-indigo-600 hover:bg-indigo-50 rounded-lg transition-colors"
                              title="View details"
                              aria-label={`Open ${student.name}`}
                            >
                              <span className="material-symbols-outlined text-[18px]">
                                open_in_new
                              </span>
                            </button>
                            <button
                              onClick={() => handleRemoveStudent(student.id)}
                              className="p-2 text-red-600 hover:bg-red-50 rounded-lg transition-colors"
                              title="Remove from group"
                              aria-label={`Remove ${student.name} from the group`}
                            >
                              <span className="material-symbols-outlined text-[18px]">
                                person_remove
                              </span>
                            </button>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>

              {/* Group Info Sidebar */}
              <div className="space-y-4">
                {/* Notes */}
                <div className="bg-white rounded-lg border border-slate-200 p-4">
                  <h3 className="text-sm font-semibold text-slate-700 mb-3">Group Notes</h3>
                  <p className="text-sm text-slate-600 whitespace-pre-wrap">
                    {group.notes || "No notes yet"}
                  </p>
                </div>

                {/* Schedule */}
                {group.recurring_schedule && (
                  <div className="bg-white rounded-lg border border-slate-200 p-4">
                    <h3 className="text-sm font-semibold text-slate-700 mb-3">Weekly Schedule</h3>
                    <p className="text-sm text-slate-600">
                      {weeklyTimeText(group.recurring_schedule)} ({group.recurring_schedule.duration} min)
                    </p>
                  </div>
                )}

                {/* Quick Stats */}
                <div className="bg-white rounded-lg border border-slate-200 p-4">
                  <h3 className="text-sm font-semibold text-slate-700 mb-3">Statistics</h3>
                  <div className="space-y-3">
                    <div className="flex items-center justify-between">
                      <span className="text-sm text-slate-600">Total Students</span>
                      <span className="text-sm font-bold text-slate-900">{students.length}</span>
                    </div>
                    <div className="flex items-center justify-between">
                      <span className="text-sm text-slate-600">Active</span>
                      <span className="text-sm font-bold text-emerald-600">
                        {students.filter((s) => s.status === "ACTIVE").length}
                      </span>
                    </div>
                    <div className="flex items-center justify-between">
                      <span className="text-sm text-slate-600">Paused</span>
                      <span className="text-sm font-bold text-slate-600">
                        {students.filter((s) => s.status === "PAUSED").length}
                      </span>
                    </div>
                  </div>
                </div>

                {/* Lesson History */}
                <div className="bg-white rounded-lg border border-slate-200 p-4">
                  <h3 className="text-sm font-semibold text-slate-700 mb-3">
                    Lesson History ({history.length})
                  </h3>
                  <div className="max-h-96 overflow-y-auto">
                    <LessonHistoryList entries={history} />
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </main>

      {showEditModal && (
        <GroupDialog
          group={group}
          onClose={() => setShowEditModal(false)}
          onSave={async (changes) => {
            setGroup(await updateGroup(groupId, changes));
            setShowEditModal(false);
          }}
        />
      )}

      {showAddStudentModal && (
        <PickDialog
          title="Add students to the group"
          empty="All students are in a group already."
          items={allStudents
            .filter((student) => !student.group_id)
            .map((student) => ({ id: student.id, name: student.name, detail: student.level }))}
          onClose={() => setShowAddStudentModal(false)}
          onPick={async (ids) => {
            await Promise.all(ids.map((id) => updateStudent(id, { group_id: groupId })));
            setShowAddStudentModal(false);
            await loadData();
          }}
        />
      )}

      {showDeleteModal && (
        <ConfirmDialog
          title="Delete group?"
          confirmLabel="Delete group"
          onCancel={() => setShowDeleteModal(false)}
          onConfirm={() => void handleDeleteGroup()}
        >
          {group.name} is deleted for good. Its students stay and have individual lessons.
        </ConfirmDialog>
      )}
    </div>
  );
}
