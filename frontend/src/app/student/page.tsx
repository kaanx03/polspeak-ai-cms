"use client";

import { useState, useEffect } from "react";
import { useRouter } from "next/navigation";
import Image from "next/image";
import Link from "next/link";
import {
  ApiError,
  changePassword,
  errorMessage,
  getCurrentUser,
  logout,
  fetchStudentByUserId,
  fetchStudentHomework,
  fetchSharedLessonsForStudent,
  fetchLessonContentById,
  fetchStudentUnreadCount,
  type StudentHomework,
  type SharedLesson,
  type LessonContent,
} from "@/lib/api";
import Conversation from "@/components/Conversation";
import NotificationBell from "@/components/NotificationBell";
import { formatDate } from "@/lib/format";
import { homeworkState } from "@/lib/homework";
import { onLiveEvent } from "@/lib/live";
import { runAsync } from "@/lib/async";


/** Display name of the teacher in the conversation header. */
const TEACHER_LABEL = "Your teacher";

const t = {
  portal: "Student portal",
  navHomework: "Homework", navLessons: "Lessons", navSettings: "Settings",
  titleHomework: "Homework", subHomework: "Your homework",
  titleLessons: "Lessons", subLessons: "Lessons from your teacher",
  titleSettings: "Settings", subSettings: "Account settings",
  statPending: "Pending", statSubmitted: "Submitted", statGraded: "Graded",
  noHomework: "No homework", noHomeworkDesc: "Your teacher has not assigned any homework yet.",
  dueDate: "Due",
  noLessons: "No lessons", noLessonsDesc: "Your teacher has not shared any lessons yet.",
  untitledLesson: "Untitled lesson",
  modules: (n: number) => (n === 1 ? "module" : "modules"),
  startLesson: "Start", signOut: "Sign out", student: "Student", loading: "Loading...",
  notLinkedTitle: "Account not linked",
  notLinkedDesc: "Your account is not linked to a student profile. Please contact your teacher.",
  accountLabel: "Student account",
  changePw: "Change password", changePwDesc: "Update your account password",
  currentPw: "Current password", currentPwPlaceholder: "Enter your current password",
  newPw: "New password", newPwPlaceholder: "At least 8 characters",
  confirmPw: "Confirm new password", confirmPwPlaceholder: "Repeat the new password",
  pwTooShort: "The password must be at least 8 characters long.", pwMismatch: "The passwords do not match.",
  pwIncorrect: "Your current password is incorrect.", pwFailed: "The password could not be updated.",
  pwSuccess: "Your password has been updated.", saving: "Saving...", updatePw: "Update password",
  navMessages: "Messages", titleMessages: "Messages", subMessages: "Your conversation with your teacher",
  notAvailable: "Not available now",
  msgEmptyDesc: "Write to your teacher!",
};

// Settings panel
function SettingsPanel({
  studentName, onSignOut,
}: {
  studentName: string;
  onSignOut: () => void;
}) {
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [pwLoading, setPwLoading] = useState(false);
  const [pwError, setPwError] = useState("");
  const [pwSuccess, setPwSuccess] = useState(false);

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setPwError("");
    setPwSuccess(false);
    if (newPassword.length < 8) { setPwError(t.pwTooShort); return; }
    if (newPassword !== confirmPassword) { setPwError(t.pwMismatch); return; }
    setPwLoading(true);
    try {
      await changePassword(currentPassword, newPassword);
      setPwSuccess(true);
      setCurrentPassword(""); setNewPassword(""); setConfirmPassword("");
    } catch (err) {
      setPwError(err instanceof ApiError && err.status === 400 ? t.pwIncorrect : errorMessage(err) || t.pwFailed);
    } finally {
      setPwLoading(false);
    }
  };



  return (
    <div className="space-y-4">
      {/* Profile card */}
      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
        <div className="flex items-center gap-4">
          <div className="size-14 rounded-2xl bg-gradient-to-br from-indigo-500 to-purple-600 flex items-center justify-center shrink-0">
            <span className="text-white font-bold text-xl">{studentName.charAt(0).toUpperCase()}</span>
          </div>
          <div>
            <p className="font-bold text-navy-dark text-lg">{studentName}</p>
            <p className="text-sm text-slate-500">{t.accountLabel}</p>
          </div>
        </div>
      </div>

      {/* Change password */}
      <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
        <h3 className="font-bold text-navy-dark mb-1">{t.changePw}</h3>
        <p className="text-sm text-slate-500 mb-5">{t.changePwDesc}</p>
        <form onSubmit={handleChangePassword} className="space-y-4">
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1.5">{t.currentPw}</label>
            <div className="relative">
              <span className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none">
                <span className="material-symbols-outlined text-slate-400 text-lg">lock</span>
              </span>
              <input
                type="password"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                required
                disabled={pwLoading}
                placeholder={t.currentPwPlaceholder}
                className="w-full h-11 pl-10 pr-4 rounded-xl bg-slate-50 border border-slate-200 text-sm focus:ring-2 focus:ring-navy-dark focus:border-navy-dark transition-all outline-none"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1.5">{t.newPw}</label>
            <div className="relative">
              <span className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none">
                <span className="material-symbols-outlined text-slate-400 text-lg">lock_open</span>
              </span>
              <input
                type="password"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                required
                disabled={pwLoading}
                placeholder={t.newPwPlaceholder}
                className="w-full h-11 pl-10 pr-4 rounded-xl bg-slate-50 border border-slate-200 text-sm focus:ring-2 focus:ring-navy-dark focus:border-navy-dark transition-all outline-none"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-600 mb-1.5">{t.confirmPw}</label>
            <div className="relative">
              <span className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none">
                <span className="material-symbols-outlined text-slate-400 text-lg">lock_open</span>
              </span>
              <input
                type="password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                required
                disabled={pwLoading}
                placeholder={t.confirmPwPlaceholder}
                className="w-full h-11 pl-10 pr-4 rounded-xl bg-slate-50 border border-slate-200 text-sm focus:ring-2 focus:ring-navy-dark focus:border-navy-dark transition-all outline-none"
              />
            </div>
          </div>
          {pwError && (
            <div className="flex items-center gap-2 bg-red-50 border border-red-200 rounded-xl px-3 py-2.5 text-sm text-red-600">
              <span className="material-symbols-outlined text-base">error</span>
              {pwError}
            </div>
          )}
          {pwSuccess && (
            <div className="flex items-center gap-2 bg-emerald-50 border border-emerald-200 rounded-xl px-3 py-2.5 text-sm text-emerald-700">
              <span className="material-symbols-outlined text-base">check_circle</span>
              {t.pwSuccess}
            </div>
          )}
          <button
            type="submit"
            disabled={pwLoading}
            className="w-full h-11 bg-navy-dark hover:bg-navy-light text-white font-semibold rounded-xl transition-all disabled:opacity-60 flex items-center justify-center gap-2"
          >
            {pwLoading ? (
              <>
                <svg className="h-4 w-4 animate-spin" viewBox="0 0 24 24" fill="none">
                  <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                  <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4z" />
                </svg>
                {t.saving}
              </>
            ) : t.updatePw}
          </button>
        </form>
      </div>

      {/* Sign out */}
      <button
        onClick={onSignOut}
        className="w-full flex items-center justify-center gap-2 h-11 rounded-2xl border border-red-200 bg-red-50 text-red-600 hover:bg-red-100 transition-colors font-semibold text-sm"
      >
        <span className="material-symbols-outlined text-base">logout</span>
        {t.signOut}
      </button>
    </div>
  );
}

interface SharedLessonWithContent extends SharedLesson {
  lesson?: LessonContent;
}

export default function StudentPage() {
  const router = useRouter();
  const [studentName, setStudentName] = useState("");
  const [studentId, setStudentId] = useState<string | null>(null);
  const [homework, setHomework] = useState<StudentHomework[]>([]);
  const [sharedLessons, setSharedLessons] = useState<SharedLessonWithContent[]>([]);
  const [loading, setLoading] = useState(true);
  const [activeTab, setActiveTab] = useState<"homework" | "lessons" | "settings" | "messages">("homework");

  const teacherName = TEACHER_LABEL;


  const [msgUnread, setMsgUnread] = useState(0);

  const loadStudentData = async () => {
    try {
      const user = await getCurrentUser();
      if (!user) { router.push("/login"); return; }

      const student = await fetchStudentByUserId(user.id);
      if (!student) { setLoading(false); return; }

      setStudentName(student.name);
      setStudentId(student.id);

      const [hw, shared] = await Promise.all([
        fetchStudentHomework(student.id),
        fetchSharedLessonsForStudent(student.id),
      ]);

      setHomework(hw);

      const sharedWithContent = await Promise.all(
        shared.map(async (s) => {
          const lesson = s.available ? await fetchLessonContentById(s.lesson_content_id) : null;
          return { ...s, lesson: lesson ?? undefined };
        })
      );
      setSharedLessons(sharedWithContent);
    } catch (err) {
      console.error("Error loading student data:", err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { runAsync(loadStudentData); }, []);

  useEffect(() => {
    if (!studentId) return;
    const refresh = () => runAsync(async () => setMsgUnread(await fetchStudentUnreadCount(studentId)));
    refresh();
    return onLiveEvent((event) => {
      if (event.kind === "message") refresh();
    });
  }, [studentId]);

  const handleSignOut = async () => {
    await logout();
    router.push("/login");
  };

  const getLevelColor = (level: string) => {
    const colors: Record<string, string> = {
      a1: "bg-green-100 text-green-700", a2: "bg-teal-100 text-teal-700",
      b1: "bg-blue-100 text-blue-700", b2: "bg-indigo-100 text-indigo-700",
      c1: "bg-purple-100 text-purple-700", c2: "bg-pink-100 text-pink-700",
    };
    return colors[level?.toLowerCase()] || "bg-slate-100 text-slate-700";
  };

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-slate-50">
        <div className="flex flex-col items-center gap-4">
          <div className="size-12 border-4 border-indigo-200 border-t-indigo-600 rounded-full animate-spin" />
          <p className="text-slate-600 text-sm font-medium">{t.loading}</p>
        </div>
      </div>
    );
  }

  if (!studentId) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-slate-50 p-4">
        <div className="bg-white rounded-2xl shadow-sm border border-slate-200 p-8 max-w-md w-full text-center">
          <div className="size-16 rounded-full bg-red-100 flex items-center justify-center mx-auto mb-4">
            <span className="material-symbols-outlined text-red-500 text-3xl">error</span>
          </div>
          <h2 className="text-lg font-bold text-slate-800 mb-2">{t.notLinkedTitle}</h2>
          <p className="text-slate-500 text-sm mb-6">{t.notLinkedDesc}</p>
          <button onClick={handleSignOut} className="w-full h-11 bg-slate-800 text-white font-semibold rounded-xl hover:bg-slate-700 transition-colors">
            {t.signOut}
          </button>
        </div>
      </div>
    );
  }

  const pendingCount = homework.filter((h) => h.status === "PENDING").length;
  const submittedCount = homework.filter((h) => h.status === "SUBMITTED").length;
  const gradedCount = homework.filter((h) => h.status === "GRADED").length;

  const navItems = [
    { tab: "homework" as const, label: t.navHomework, icon: "assignment", badge: pendingCount },
    { tab: "lessons" as const, label: t.navLessons, icon: "menu_book", badge: sharedLessons.length },
    { tab: "messages" as const, label: t.navMessages, icon: "chat_bubble", badge: msgUnread },
  ];

  const pageTitles: Record<string, { title: string; sub: string }> = {
    homework: { title: t.titleHomework, sub: t.subHomework },
    lessons: { title: t.titleLessons, sub: t.subLessons },
    settings: { title: t.titleSettings, sub: t.subSettings },
    messages: { title: t.titleMessages, sub: t.subMessages },
  };

  return (
    <div className="flex h-screen bg-bg-main overflow-hidden">
      <NotificationBell className="!fixed top-3 right-4 z-50" />

      {/* ── Sidebar ── desktop */}
      <aside className="hidden xl:flex w-64 bg-[#00132c] flex-col shrink-0 border-r border-[#0f2545]/50">
        <div className="p-5 flex items-center gap-3">
          <Image src="/logo.svg" alt="PolSpeak" width={40} height={40} className="size-10 rounded-xl shadow-lg" />
          <div>
            <h1 className="text-white text-lg font-bold leading-tight">PolSpeak</h1>
            <p className="text-slate-400 text-xs">{t.portal}</p>
          </div>
        </div>
        <nav className="flex-1 px-4 flex flex-col gap-1 mt-2">
          {navItems.map(({ tab, label, icon, badge }) => {
            const active = activeTab === tab;
            return (
              <button
                key={tab}
                onClick={() => setActiveTab(tab)}
                className={`flex items-center gap-3 px-3 py-3 rounded-lg transition-colors w-full text-left ${active ? "bg-white/10 text-white shadow-sm ring-1 ring-white/5" : "text-slate-400 hover:bg-white/5 hover:text-white"}`}
              >
                <span className="material-symbols-outlined" style={active ? { fontVariationSettings: "'FILL' 1" } : undefined}>
                  {icon}
                </span>
                <span className={`text-sm flex-1 ${active ? "font-bold" : "font-medium"}`}>{label}</span>
                {badge > 0 && (
                  <span className={`text-[11px] px-1.5 py-0.5 rounded-full font-bold ${active ? "bg-white/20 text-white" : "bg-white/10 text-slate-300"}`}>{badge}</span>
                )}
              </button>
            );
          })}
        </nav>
        <div className="p-4 border-t border-white/5 flex flex-col gap-1">
          <button
            onClick={() => setActiveTab("settings")}
            className={`flex items-center gap-3 px-3 py-3 rounded-lg transition-colors w-full text-left ${activeTab === "settings" ? "bg-white/10 text-white ring-1 ring-white/5" : "text-slate-400 hover:bg-white/5 hover:text-white"}`}
          >
            <span className="material-symbols-outlined" style={activeTab === "settings" ? { fontVariationSettings: "'FILL' 1" } : undefined}>settings</span>
            <span className={`text-sm ${activeTab === "settings" ? "font-bold" : "font-medium"}`}>{t.navSettings}</span>
          </button>
          <button
            onClick={handleSignOut}
            className="flex items-center gap-3 px-3 py-3 rounded-lg transition-colors text-slate-400 hover:bg-red-500/10 hover:text-red-400 group w-full text-left"
          >
            <span className="material-symbols-outlined group-hover:text-red-400 transition-colors">logout</span>
            <span className="text-sm font-medium">{t.signOut}</span>
          </button>
          <div className="flex items-center gap-3 px-3 py-3 mt-1">
            <div className="size-8 rounded-full bg-indigo-600 flex items-center justify-center shrink-0">
              <span className="text-white text-xs font-bold">{studentName.charAt(0).toUpperCase()}</span>
            </div>
            <div className="min-w-0">
              <p className="text-white text-xs font-semibold truncate">{studentName}</p>
              <p className="text-slate-400 text-[10px]">{t.student}</p>
            </div>
          </div>
        </div>
      </aside>

      {/* ── Main content ── */}
      <main className={`flex-1 ${activeTab === "messages" ? "overflow-hidden" : "overflow-y-auto"}`}>

        {/* ── Messages Tab (full-height chat) ── */}
        {activeTab === "messages" && (
          <div className="flex flex-col h-full overflow-hidden bg-slate-50">
            {/* Chat header */}
            <div className="bg-white border-b border-slate-200 px-4 py-3 flex items-center gap-3 shrink-0">
              <div className="size-9 rounded-full bg-indigo-600 flex items-center justify-center text-white font-bold text-sm shrink-0">
                {teacherName.charAt(0).toUpperCase()}
              </div>
              <div>
                <p className="font-semibold text-slate-800 text-sm">{teacherName}</p>
              </div>
            </div>

            <Conversation studentId={studentId} me="student" hint={t.msgEmptyDesc} onRead={() => setMsgUnread(0)} />
          </div>
        )}

        {/* ── Other Tabs ── */}
        {activeTab !== "messages" && (
        <div className="max-w-5xl mx-auto px-4 sm:px-6 py-6 sm:py-8 pb-24 xl:pb-8">

          {/* Page header */}
          <div className="flex flex-col wide:flex-row wide:items-center wide:justify-between gap-3 mb-6 wide:mb-8">
            <div>
              <h1 className="text-lg sm:text-xl md:text-2xl lg:text-3xl font-bold text-navy-dark tracking-tight">{pageTitles[activeTab].title}</h1>
              <p className="text-text-muted text-xs sm:text-sm mt-0.5">{pageTitles[activeTab].sub}</p>
            </div>
          </div>

          {/* Stats — homework tab only */}
          {activeTab === "homework" && (
            <div className="grid grid-cols-3 gap-2.5 sm:gap-4 mb-6 sm:mb-8">
              {[
                { count: pendingCount, label: t.statPending, bg: "bg-amber-50", ring: "ring-amber-100", icon: "hourglass_empty", color: "text-amber-600", accent: "border-amber-200" },
                { count: submittedCount, label: t.statSubmitted, bg: "bg-blue-50", ring: "ring-blue-100", icon: "task_alt", color: "text-blue-600", accent: "border-blue-200" },
                { count: gradedCount, label: t.statGraded, bg: "bg-emerald-50", ring: "ring-emerald-100", icon: "workspace_premium", color: "text-emerald-600", accent: "border-emerald-200" },
              ].map(({ count, label, bg, ring, icon, color, accent }) => (
                <div key={label} className={`bg-white rounded-2xl border ${accent} p-3 sm:p-5 flex flex-col sm:flex-row items-center sm:gap-4 gap-1.5`}>
                  <div className={`size-9 sm:size-12 rounded-xl ${bg} ring-4 ${ring} flex items-center justify-center shrink-0`}>
                    <span className={`material-symbols-outlined ${color} text-[18px] sm:text-2xl`}>{icon}</span>
                  </div>
                  <div className="text-center sm:text-left">
                    <p className="text-2xl font-bold text-navy-dark leading-none">{count}</p>
                    <p className="text-[10px] sm:text-xs text-slate-500 font-medium mt-0.5">{label}</p>
                  </div>
                </div>
              ))}
            </div>
          )}

        {/* Settings Tab */}
        {activeTab === "settings" && (
          <SettingsPanel
            studentName={studentName}
            onSignOut={handleSignOut}
          />
        )}

        {/* Homework Tab */}
        {activeTab === "homework" && (
          <div className="space-y-2.5">
            {homework.length === 0 ? (
              <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center shadow-sm">
                <div className="size-16 rounded-full bg-amber-50 flex items-center justify-center mx-auto mb-4">
                  <span className="material-symbols-outlined text-amber-400 text-3xl">assignment</span>
                </div>
                <p className="text-slate-800 font-semibold mb-1">{t.noHomework}</p>
                <p className="text-slate-400 text-sm">{t.noHomeworkDesc}</p>
              </div>
            ) : (
              homework.map((hw) => {
                const info = homeworkState(hw);
                return (
                  <button
                    key={hw.id}
                    onClick={() => router.push(`/student/homework/${hw.id}`)}
                    className="w-full bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-sm hover:shadow-md transition-shadow text-left flex items-center gap-3 p-4 cursor-pointer"
                  >
                    <div className={`size-2.5 rounded-full shrink-0 ${info.dot}`} />
                    <div className="flex-1 min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <p className="font-semibold text-navy-dark text-sm">{hw.title}</p>
                        <span className={`text-[11px] font-semibold px-2 py-0.5 rounded-full ${info.badge}`}>{info.label}</span>
                      </div>
                      {hw.due_date && (
                        <p className="text-[11px] text-slate-400 mt-0.5">
                          {t.dueDate} {formatDate(hw.due_date)}
                        </p>
                      )}
                    </div>
                    <span className="material-symbols-outlined text-slate-400 text-xl shrink-0">chevron_right</span>
                  </button>
                );
              })
            )}
          </div>
        )}

        {/* Lessons Tab */}
        {activeTab === "lessons" && (
          <div className="space-y-2.5">
            {sharedLessons.length === 0 ? (
              <div className="bg-white rounded-2xl border border-slate-200 p-12 text-center shadow-sm">
                <div className="size-16 rounded-full bg-indigo-50 flex items-center justify-center mx-auto mb-4">
                  <span className="material-symbols-outlined text-indigo-400 text-3xl">menu_book</span>
                </div>
                <p className="text-slate-800 font-semibold mb-1">{t.noLessons}</p>
                <p className="text-slate-400 text-sm">{t.noLessonsDesc}</p>
              </div>
            ) : (
              sharedLessons.map((sl) => (
                <div key={sl.id} className="bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-sm hover:shadow-md transition-shadow">
                  <div className="p-4 flex items-center gap-4">
                    <div className="size-11 rounded-xl bg-indigo-600 flex items-center justify-center shrink-0">
                      <span className="material-symbols-outlined text-white text-xl">auto_stories</span>
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className="font-bold text-navy-dark truncate text-sm">{sl.lesson?.title || t.untitledLesson}</p>
                      <div className="flex items-center gap-2 mt-1">
                        {sl.lesson?.level && (
                          <span className={`text-[11px] font-semibold px-2 py-0.5 rounded-full ${getLevelColor(sl.lesson.level)}`}>
                            {sl.lesson.level.toUpperCase()}
                          </span>
                        )}
                        {sl.lesson?.modules && (
                          <span className="text-xs text-slate-400">{sl.lesson.modules.length} {t.modules(sl.lesson.modules.length)}</span>
                        )}
                      </div>
                    </div>
                    {sl.lesson ? (
                    <Link
                      href={`/lessons/${sl.lesson.level.toLowerCase()}/${sl.lesson_content_id}/present`}
                      className="shrink-0 flex items-center gap-1.5 px-3.5 h-9 bg-indigo-600 text-white text-sm font-bold rounded-xl hover:bg-indigo-700 transition-colors"
                    >
                      <span className="material-symbols-outlined text-base">play_arrow</span>
                      {t.startLesson}
                    </Link>
                    ) : (
                      <span className="text-xs text-slate-400">{t.notAvailable}</span>
                    )}
                  </div>
                </div>
              ))
            )}
          </div>
        )}
        </div>
        )}
      </main>

      {/* ── Bottom nav ── mobile */}
      <nav className="xl:hidden fixed bottom-0 left-0 right-0 z-40 bg-[#00132c] border-t border-[#0f2545]/50">
        <div className="flex items-center justify-around px-1 py-2">
          {navItems.map(({ tab, label, icon }) => {
            const active = activeTab === tab;
            return (
              <button
                key={tab}
                onClick={() => setActiveTab(tab)}
                className={`flex flex-col items-center gap-1 px-3 py-2 rounded-lg transition-all min-w-[60px] ${active ? "text-indigo-300" : "text-slate-400 hover:text-white"}`}
              >
                <span className="material-symbols-outlined text-[24px]" style={active ? { fontVariationSettings: "'FILL' 1" } : undefined}>{icon}</span>
                <span className="text-[10px] font-medium">{label}</span>
              </button>
            );
          })}
          <button
            onClick={() => setActiveTab("settings")}
            className={`flex flex-col items-center gap-1 px-3 py-2 rounded-lg transition-all min-w-[60px] ${activeTab === "settings" ? "text-indigo-300" : "text-slate-400 hover:text-white"}`}
          >
            <span className="material-symbols-outlined text-[24px]" style={activeTab === "settings" ? { fontVariationSettings: "'FILL' 1" } : undefined}>settings</span>
            <span className="text-[10px] font-medium">{t.navSettings}</span>
          </button>
        </div>
      </nav>

    </div>
  );
}
