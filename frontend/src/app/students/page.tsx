"use client";

import { useState, useEffect } from "react";
import { useRouter } from "next/navigation";
import Sidebar from "@/components/Sidebar";
import {
  createGroup,
  createStudent,
  createStudentAccount,
  errorMessage,
  fetchAllStudentHomework,
  fetchGroups,
  fetchLessonHistory,
  fetchStudents,
  type Group,
  type Student,
} from "@/lib/api";
import Avatar from "@/components/Avatar";
import AddStudentDialog from "@/components/students/AddStudentDialog";
import GroupDialog from "@/components/students/GroupDialog";
import { useToast } from "@/contexts/ToastContext";
import { runAsync } from "@/lib/async";
import { LEVEL_COLORS, LEVEL_LABELS } from "@/lib/levels";

/** Numbers that the cards show, keyed by student id. */
type Counts = Partial<Record<string, number>>;

function countByStudent(entries: { student_id?: string | null }[]): Counts {
  const counts: Counts = {};
  for (const { student_id: id } of entries) if (id) counts[id] = (counts[id] ?? 0) + 1;
  return counts;
}

export default function StudentsPage() {
  const router = useRouter();
  const { showToast } = useToast();
  const [students, setStudents] = useState<Student[]>([]);
  const [groups, setGroups] = useState<Group[]>([]);
  const [lessonCounts, setLessonCounts] = useState<Counts>({});
  const [homeworkCounts, setHomeworkCounts] = useState<Counts>({});
  const [activeTab, setActiveTab] = useState<"individual" | "groups">("individual");
  const [showAddModal, setShowAddModal] = useState(false);
  const [showAddGroupModal, setShowAddGroupModal] = useState(false);
  const [createdCredentials, setCreatedCredentials] = useState<{ email: string; password: string } | null>(null);
  const [copiedField, setCopiedField] = useState<"email" | "password" | null>(null);

  const loadData = async () => {
    const [allStudents, allGroups, history, homework] = await Promise.all([
      fetchStudents(),
      fetchGroups(),
      fetchLessonHistory(),
      fetchAllStudentHomework(),
    ]);
    setStudents(allStudents);
    setGroups(allGroups);
    setLessonCounts(countByStudent(history));
    setHomeworkCounts(countByStudent(homework.filter((entry) => entry.status === "PENDING")));
  };

  useEffect(() => {
    runAsync(loadData);
  }, []);


  const handleStudentClick = (studentId: string) => {
    router.push(`/students/${studentId}`);
  };

  const handleGroupClick = (groupId: string) => {
    router.push(`/students/groups/${groupId}`);
  };

  const individualStudents = students.filter((s) => !s.group_id);

  return (
    <div className="flex h-screen w-full overflow-hidden">
      <Sidebar />

      <main className="flex-1 flex flex-col h-full overflow-hidden bg-slate-50/50 pb-16 md:pb-20 xl:pb-0">
        {/* Header */}
        <div className="flex-shrink-0 bg-white border-b border-[#e2e8f0] px-3 md:px-6 py-4 md:py-5">
          <div className="max-w-7xl mx-auto">
            <div className="flex flex-col xl:flex-row xl:items-center xl:justify-between gap-3 xl:pr-14">
              <div className="min-w-0 flex-1">
                <h2 className="text-xl md:text-2xl lg:text-3xl font-bold text-[#1e293b] tracking-tight truncate">
                  Students
                </h2>
                <p className="text-[#64748b] text-xs md:text-sm mt-1 hidden sm:block">
                  Manage your students and groups
                </p>
              </div>

              <div className="flex items-center gap-2">
                <button
                  onClick={() => setShowAddGroupModal(true)}
                  className="flex items-center gap-1.5 px-3 py-2 bg-blue-600 hover:bg-blue-700 text-white text-xs font-medium rounded-lg transition-colors cursor-pointer"
                >
                  <span className="material-symbols-outlined text-[18px]">group_add</span>
                  <span>New Group</span>
                </button>
                <button
                  onClick={() => setShowAddModal(true)}
                  className="flex items-center gap-1.5 px-3 py-2 bg-[#00132c] hover:bg-[#0f2545] text-white text-xs font-medium rounded-lg transition-colors cursor-pointer"
                >
                  <span className="material-symbols-outlined text-[18px]">person_add</span>
                  <span>Add Student</span>
                </button>
              </div>
            </div>

            {/* Stats */}
            <div className="grid grid-cols-2 md:grid-cols-4 gap-2 md:gap-3 mt-4 md:mt-6">
              <div className="p-2.5 md:p-3 rounded-lg border border-slate-200 bg-white">
                <p className="text-[10px] md:text-xs text-slate-600 font-medium">Total Students</p>
                <p className="text-lg md:text-xl font-bold text-slate-900 mt-0.5">{students.length}</p>
              </div>
              <div className="p-2.5 md:p-3 rounded-lg border border-slate-200 bg-white">
                <p className="text-[10px] md:text-xs text-slate-600 font-medium">Active</p>
                <p className="text-lg md:text-xl font-bold text-emerald-600 mt-0.5">
                  {students.filter((s) => s.status === "ACTIVE").length}
                </p>
              </div>
              <div className="p-2.5 md:p-3 rounded-lg border border-slate-200 bg-white">
                <p className="text-[10px] md:text-xs text-slate-600 font-medium">Individual</p>
                <p className="text-lg md:text-xl font-bold text-indigo-600 mt-0.5">
                  {individualStudents.length}
                </p>
              </div>
              <div className="p-2.5 md:p-3 rounded-lg border border-slate-200 bg-white">
                <p className="text-[10px] md:text-xs text-slate-600 font-medium">Groups</p>
                <p className="text-lg md:text-xl font-bold text-blue-600 mt-0.5">
                  {groups.length}
                </p>
              </div>
            </div>

            {/* Tabs */}
            <div className="flex gap-2 mt-4">
              <button
                onClick={() => setActiveTab("individual")}
                className={`px-4 py-2 text-sm font-medium rounded-lg transition-colors flex items-center gap-2 ${
                  activeTab === "individual"
                    ? "bg-indigo-600 text-white"
                    : "bg-white text-slate-600 border border-slate-200 hover:bg-slate-50"
                }`}
              >
                <span className="material-symbols-outlined text-[18px]">person</span>
                Individual ({individualStudents.length})
              </button>
              <button
                onClick={() => setActiveTab("groups")}
                className={`px-4 py-2 text-sm font-medium rounded-lg transition-colors flex items-center gap-2 ${
                  activeTab === "groups"
                    ? "bg-blue-600 text-white"
                    : "bg-white text-slate-600 border border-slate-200 hover:bg-slate-50"
                }`}
              >
                <span className="material-symbols-outlined text-[18px]">groups</span>
                Groups ({groups.length})
              </button>
            </div>
          </div>
        </div>

        {/* Content */}
        <div className="flex-1 overflow-y-auto p-3 md:p-6">
          <div className="max-w-7xl mx-auto">
            {/* Individual Students Tab */}
            {activeTab === "individual" && (
              <>
                {individualStudents.length === 0 ? (
                  <div className="flex flex-col items-center justify-center h-96 text-center">
                    <div className="size-16 rounded-full bg-slate-100 flex items-center justify-center mb-4">
                      <span className="material-symbols-outlined text-3xl text-slate-400">person</span>
                    </div>
                    <h3 className="text-lg font-bold text-[#1e293b] mb-2">No individual students yet</h3>
                    <p className="text-slate-500 text-sm mb-4">
                      Add your first student to start tracking their progress
                    </p>
                    <button
                      onClick={() => setShowAddModal(true)}
                      className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg transition-colors cursor-pointer"
                    >
                      Add Student
                    </button>
                  </div>
                ) : (
                  <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-3 md:gap-4">
                    {individualStudents.map((student) => (
                      <div
                        key={student.id}
                        onClick={() => handleStudentClick(student.id)}
                        className="bg-white rounded-lg border-2 border-slate-200 hover:border-indigo-400 hover:shadow-lg p-4 transition-all cursor-pointer group"
                      >
                        <div className="flex items-start gap-3 mb-3">
                          <Avatar initials={student.initials} color={student.color} className="size-12 text-sm" />
                          <div className="min-w-0 flex-1">
                            <h3 className="text-base font-bold text-slate-900 truncate group-hover:text-indigo-600 transition-colors">
                              {student.name}
                            </h3>
                            <div className="flex items-center gap-1.5 mt-1 flex-wrap">
                              <span
                                className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium border ${LEVEL_COLORS[student.level]}`}
                              >
                                {LEVEL_LABELS[student.level]}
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
                            </div>
                          </div>
                        </div>

                        {/* Quick Stats */}
                        <div className="grid grid-cols-3 gap-2 text-center pt-3 border-t border-slate-100">
                          <div>
                            <p className="text-xs text-slate-500">Lessons</p>
                            <p className="text-sm font-bold text-slate-900">
                              {lessonCounts[student.id] ?? 0}
                            </p>
                          </div>
                          <div>
                            <p className="text-xs text-slate-500">Homework</p>
                            <p className="text-sm font-bold text-amber-600">
                              {homeworkCounts[student.id] ?? 0}
                            </p>
                          </div>
                          <div>
                            <p className="text-xs text-slate-500">Topics</p>
                            <p className="text-sm font-bold text-indigo-600">
                              {student.topics_covered.length + student.custom_topics.length}
                            </p>
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </>
            )}

            {/* Groups Tab */}
            {activeTab === "groups" && (
              <>
                {groups.length === 0 ? (
                  <div className="flex flex-col items-center justify-center h-96 text-center">
                    <div className="size-16 rounded-full bg-blue-100 flex items-center justify-center mb-4">
                      <span className="material-symbols-outlined text-3xl text-blue-600">groups</span>
                    </div>
                    <h3 className="text-lg font-bold text-[#1e293b] mb-2">No groups yet</h3>
                    <p className="text-slate-500 text-sm mb-4">
                      Create your first group to organize group lessons
                    </p>
                    <button
                      onClick={() => setShowAddGroupModal(true)}
                      className="px-4 py-2 bg-blue-600 hover:bg-blue-700 text-white text-sm font-medium rounded-lg transition-colors cursor-pointer"
                    >
                      Create Group
                    </button>
                  </div>
                ) : (
                  <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-3 md:gap-4">
                    {groups.map((group) => {
                      const groupStudents = students.filter((s) => s.group_id === group.id);
                      return (
                        <div
                          key={group.id}
                          onClick={() => handleGroupClick(group.id)}
                          className="bg-white rounded-lg border-2 border-slate-200 hover:border-blue-400 hover:shadow-lg p-4 transition-all cursor-pointer group"
                        >
                          <div className="flex items-start gap-3 mb-3">
                            <div
                              style={{ backgroundColor: group.color }}
                              className="size-12 rounded-full flex items-center justify-center text-white flex-shrink-0"
                            >
                              <span className="material-symbols-outlined text-2xl">groups</span>
                            </div>
                            <div className="min-w-0 flex-1">
                              <h3 className="text-base font-bold text-slate-900 truncate group-hover:text-blue-600 transition-colors">
                                {group.name}
                              </h3>
                              <div className="flex items-center gap-1.5 mt-1 flex-wrap">
                                <span
                                  className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium border ${LEVEL_COLORS[group.level]}`}
                                >
                                  {LEVEL_LABELS[group.level]}
                                </span>
                                <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-xs font-medium bg-blue-50 text-blue-700 border border-blue-100">
                                  {groupStudents.length} {groupStudents.length === 1 ? "student" : "students"}
                                </span>
                              </div>
                            </div>
                          </div>

                          {/* Group Students Preview */}
                          {groupStudents.length > 0 && (
                            <div className="pt-3 border-t border-slate-100">
                              <div className="flex -space-x-2">
                                {groupStudents.slice(0, 5).map((student) => (
                                  <span key={student.id} title={student.name}>
                                    <Avatar initials={student.initials} color={student.color} className="size-8 text-xs border-2 border-white" />
                                  </span>
                                ))}
                                {groupStudents.length > 5 && (
                                  <div className="size-8 rounded-full bg-slate-300 flex items-center justify-center text-slate-700 text-xs font-bold border-2 border-white">
                                    +{groupStudents.length - 5}
                                  </div>
                                )}
                              </div>
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                )}
              </>
            )}
          </div>
        </div>
      </main>

      {/* Student Created - Credentials Modal */}
      {createdCredentials && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
          <div className="bg-white rounded-2xl shadow-2xl max-w-sm w-full p-6">
            <div className="flex flex-col items-center text-center mb-6">
              <div className="size-14 rounded-full bg-emerald-100 flex items-center justify-center mb-3">
                <span className="material-symbols-outlined text-emerald-600 text-3xl">check_circle</span>
              </div>
              <h3 className="text-lg font-bold text-slate-900">Student Created!</h3>
              <p className="text-slate-500 text-sm mt-1">Share these login credentials with the student.</p>
            </div>

            <div className="bg-slate-50 rounded-xl p-4 border border-slate-200 mb-5 space-y-2">
              <div className="flex items-center gap-2">
                <span className="text-xs font-medium text-slate-500 w-16 shrink-0">Email</span>
                <span className="text-sm font-mono text-slate-800 truncate flex-1">{createdCredentials.email}</span>
              </div>
              <div className="border-t border-slate-200" />
              <div className="flex items-center gap-2">
                <span className="text-xs font-medium text-slate-500 w-16 shrink-0">Password</span>
                <span className="text-sm font-mono text-slate-800 flex-1">{createdCredentials.password}</span>
              </div>
            </div>

            <div className="flex gap-2">
              <button
                onClick={() => {
                  navigator.clipboard.writeText(`Email: ${createdCredentials.email}\nPassword: ${createdCredentials.password}`);
                  setCopiedField("email");
                  setTimeout(() => setCopiedField(null), 2000);
                }}
                className="flex-1 h-11 flex items-center justify-center gap-2 bg-slate-100 hover:bg-slate-200 text-slate-700 font-semibold rounded-xl transition-colors"
              >
                <span className="material-symbols-outlined text-sm">
                  {copiedField === "email" ? "check" : "content_copy"}
                </span>
                {copiedField === "email" ? "Copied!" : "Copy All"}
              </button>
              <button
                onClick={() => setCreatedCredentials(null)}
                className="flex-1 h-11 bg-navy-dark hover:bg-navy-light text-white font-semibold rounded-xl transition-colors"
              >
                Done
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Add Student Modal */}
      {showAddModal && (
        <AddStudentDialog
          groups={groups}
          onClose={() => setShowAddModal(false)}
          onSave={async (student, password) => {
            const created = await createStudent(student);
            setShowAddModal(false);
            const { email } = student;
            try {
              await createStudentAccount(created.id, { email, password });
              setCreatedCredentials({ email, password });
            } catch (error) {
              showToast(`The student was created, but without a login: ${errorMessage(error)}`, "error");
            }
            await loadData();
          }}
        />
      )}

      {/* Add Group Modal */}
      {showAddGroupModal && (
        <GroupDialog
          onClose={() => setShowAddGroupModal(false)}
          onSave={async (group) => {
            await createGroup(group);
            setShowAddGroupModal(false);
            await loadData();
          }}
        />
      )}
    </div>
  );
}
