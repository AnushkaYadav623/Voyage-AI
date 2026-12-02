import { useEffect, useState, type KeyboardEvent as ReactKeyboardEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ArrowLeft, Bell, CalendarDays, CheckCheck, Info, Sparkles, Vote } from "lucide-react";
import { getApiErrorMessage } from "../services/api";
import { getNotifications, getUnreadNotificationCount, markAllNotificationsRead, markNotificationRead } from "../services/collaborationService";
import { getNotificationNavigationPath } from "../utils/notificationNavigation";
import type { TripNotification } from "../types";

const icons: Record<string, typeof Bell> = {
  GENERAL: Info,
  TRIP_INVITATION: CalendarDays,
  MEMBER_JOINED: CalendarDays,
  POLL_CREATED: Vote,
  POLL_CLOSED: Vote,
  ITINERARY_GENERATED: Sparkles,
  ITINERARY_MODIFIED: Sparkles,
  EXPENSE_ADDED: CalendarDays,
  PREFERENCE_SUBMITTED: CalendarDays,
  RECOMMENDATION_GENERATED: Sparkles,
};

export default function Notifications() {
  const navigate = useNavigate();
  const [notifications, setNotifications] = useState<TripNotification[]>([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [filter, setFilter] = useState<"ALL" | "UNREAD">("ALL");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [markingNotificationId, setMarkingNotificationId] = useState<number | null>(null);

  useEffect(() => {
    let active = true;
    Promise.all([getNotifications(), getUnreadNotificationCount()])
      .then(([items, count]) => {
        if (!active) return;
        setNotifications(items);
        setUnreadCount(count);
      })
      .catch((requestError: unknown) => { if (active) setError(getApiErrorMessage(requestError)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  const openNotification = async (notification: TripNotification) => {
    if (markingNotificationId === notification.id) return;
    setError("");
    setMarkingNotificationId(notification.id);
    try {
      if (!notification.isRead) {
        const updated = await markNotificationRead(notification.id);
        setNotifications((current) => current.map((item) => item.id === updated.id ? updated : item));
        setUnreadCount((current) => Math.max(0, current - 1));
      }
      navigate(getNotificationNavigationPath(notification) ?? "/notifications");
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setMarkingNotificationId(null);
    }
  };

  const handleNotificationKeyDown = (
    event: ReactKeyboardEvent<HTMLElement>,
    notification: TripNotification,
  ) => {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      void openNotification(notification);
    }
  };

  const markAllRead = async () => {
    setError("");
    setSaving(true);
    try {
      await markAllNotificationsRead();
      setNotifications((current) => current.map((item) => ({ ...item, isRead: true })));
      setUnreadCount(0);
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  const visible = filter === "UNREAD" ? notifications.filter((item) => !item.isRead) : notifications;

  return (
    <div className="min-h-screen bg-[#f6f8f5] px-5 py-8 md:px-10">
      <main className="mx-auto max-w-5xl">
        <Link to="/dashboard" className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]"><ArrowLeft size={17} />Back to Dashboard</Link>
        <header className="mt-7 flex flex-wrap items-center justify-between gap-4"><div><h1 className="text-3xl font-bold text-[#193b35]">Notifications</h1><p className="mt-2 text-gray-500">Updates created by your trip activity.</p></div><div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-[#e1eee7] text-[#174d42]"><Bell size={27} /></div></header>
        <section className="mt-8 grid gap-4 sm:grid-cols-2"><Summary label="Notifications" value={loading ? "…" : String(notifications.length)} /><Summary label="Unread" value={loading ? "…" : String(unreadCount)} /></section>
        <section className="mt-7 flex flex-wrap items-center justify-between gap-3">
          <div className="flex gap-2">{(["ALL", "UNREAD"] as const).map((value) => <button key={value} type="button" onClick={() => setFilter(value)} className={`rounded-full px-4 py-2 text-sm font-medium ${filter === value ? "bg-[#174d42] text-white" : "border border-[#dce8df] bg-white text-gray-600"}`}>{value === "ALL" ? "All" : "Unread"}</button>)}</div>
          <button type="button" onClick={markAllRead} disabled={saving || unreadCount === 0} className="inline-flex items-center gap-2 rounded-xl border border-[#dce8df] bg-white px-4 py-2 text-sm font-semibold text-[#174d42] disabled:opacity-40"><CheckCheck size={16} />{saving ? "Updating…" : "Mark all read"}</button>
        </section>
        {error && <p role="alert" className="mt-5 rounded-xl bg-red-50 p-4 text-sm text-red-700">{error}</p>}
        <section className="mt-5 overflow-hidden rounded-2xl border border-[#e8ece7] bg-white">
          {loading ? <div className="state-panel border-0 shadow-none" role="status">Loading notifications…</div> : visible.length === 0 ? <div className="state-panel border-0 shadow-none"><Bell size={34} className="mx-auto text-[#75a995]" /><h2 className="mt-4 font-bold text-[#193b35]">{filter === "UNREAD" ? "No unread notifications" : "You’re all caught up"}</h2><p className="mt-2 text-sm text-gray-500">New trip activity will appear here.</p></div> : (
            <div className="divide-y divide-gray-100">{visible.map((notification) => {
              const Icon = icons[notification.notificationType] || Bell;
              return <article
                key={notification.id}
                role="button"
                tabIndex={0}
                aria-label={`Open notification: ${notification.message}`}
                aria-busy={markingNotificationId === notification.id}
                onClick={() => void openNotification(notification)}
                onKeyDown={(event) => handleNotificationKeyDown(event, notification)}
                className={`flex cursor-pointer flex-wrap items-start gap-4 p-5 transition hover:bg-[#edf5ef] active:scale-[0.995] focus-visible:outline focus-visible:outline-2 focus-visible:outline-inset focus-visible:outline-[#75a995] ${notification.isRead ? "bg-white" : "bg-[#f5faf6]"}`}
              >
                <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42]"><Icon size={21} /></div>
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2"><h2 className="font-bold text-[#193b35]">{formatType(notification.notificationType)}</h2>{!notification.isRead && <span className="rounded-full bg-[#e1eee7] px-2 py-1 text-xs font-semibold text-[#174d42]">New</span>}</div>
                  <p className="mt-1 text-sm leading-6 text-gray-600">{notification.message}</p>
                  <div className="mt-2 flex flex-wrap items-center gap-3 text-xs text-gray-400"><span>{formatType(notification.notificationType)}</span><span>·</span><time dateTime={notification.createdAt}>{formatDate(notification.createdAt)}</time>{notification.tripId && <span>Trip #{notification.tripId}</span>}</div>
                </div>
              </article>;
            })}</div>
          )}
        </section>
      </main>
    </div>
  );
}

function formatType(type: string) {
  return type.toLowerCase().replace(/_/g, " ").replace(/^\w/, (letter) => letter.toUpperCase());
}

function formatDate(value: string) {
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Date unavailable" : date.toLocaleString("en-IN", { day: "numeric", month: "short", year: "numeric", hour: "numeric", minute: "2-digit" });
}

function Summary({ label, value }: { label: string; value: string }) {
  return <div className="rounded-2xl border border-[#e8ece7] bg-white p-5"><p className="text-sm text-gray-500">{label}</p><p className="mt-2 text-3xl font-bold text-[#193b35]">{value}</p></div>;
}
