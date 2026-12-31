
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  ArrowLeft,
  Bell,
  CheckCheck,
  Trash2,
  CalendarDays,
  Users,
  Vote,
  Sparkles,
  Info,
} from "lucide-react";

interface Notification {
  id: number;
  title: string;
  message: string;
  category: string;
  date: string;
  read: boolean;
}

const sampleNotifications: Notification[] = [
  {
    id: 1,
    title: "Welcome to Voyage AI!",
    message: "Start planning your next group adventure.",
    category: "General",
    date: new Date().toISOString(),
    read: false,
  },
  {
    id: 2,
    title: "Complete your trip preferences",
    message: "Share your budget and interests to help your group plan.",
    category: "Trip Updates",
    date: new Date().toISOString(),
    read: false,
  },
  {
    id: 3,
    title: "Group voting is ready",
    message: "Visit the voting section to select your preferred destination.",
    category: "Voting",
    date: new Date().toISOString(),
    read: true,
  },
];

const categoryIcons: Record<string, typeof Bell> = {
  General: Info,
  "Trip Updates": CalendarDays,
  Invitations: Users,
  Voting: Vote,
  AI: Sparkles,
};

export default function Notifications() {
  const [notifications, setNotifications] = useState<Notification[]>([]);
  const [filter, setFilter] = useState("All");

  useEffect(() => {
    const saved = localStorage.getItem("voyageNotifications");

    if (saved) {
      try {
        setNotifications(JSON.parse(saved));
      } catch {
        setNotifications(sampleNotifications);
        localStorage.setItem(
          "voyageNotifications",
          JSON.stringify(sampleNotifications)
        );
      }
    } else {
      setNotifications(sampleNotifications);
      localStorage.setItem(
        "voyageNotifications",
        JSON.stringify(sampleNotifications)
      );
    }
  }, []);

  const saveNotifications = (updated: Notification[]) => {
    setNotifications(updated);
    localStorage.setItem("voyageNotifications", JSON.stringify(updated));
  };

  const unreadCount = notifications.filter((item) => !item.read).length;

  const filteredNotifications =
    filter === "All"
      ? notifications
      : notifications.filter((item) => item.category === filter);

  const markAsRead = (id: number) => {
    saveNotifications(
      notifications.map((item) =>
        item.id === id ? { ...item, read: true } : item
      )
    );
  };

  const markAllAsRead = () => {
    saveNotifications(
      notifications.map((item) => ({ ...item, read: true }))
    );
  };

  const deleteNotification = (id: number) => {
    saveNotifications(
      notifications.filter((item) => item.id !== id)
    );
  };

  const clearAll = () => {
    saveNotifications([]);
  };

  const formatDate = (date: string) => {
    const parsedDate = new Date(date);

    if (Number.isNaN(parsedDate.getTime())) return "Date unavailable";

    return parsedDate.toLocaleString("en-IN", {
      day: "numeric",
      month: "short",
      year: "numeric",
      hour: "numeric",
      minute: "2-digit",
    });
  };

  return (
    <div className="min-h-screen bg-[#f6f8f5] px-5 py-8 md:px-10">
      <main className="mx-auto max-w-5xl">
        <Link
          to="/dashboard"
          className="inline-flex items-center gap-2 text-sm font-semibold text-[#174d42]"
        >
          <ArrowLeft size={17} />
          Back to Dashboard
        </Link>

        <div className="mt-7 flex flex-wrap items-center justify-between gap-4">
          <div>
            <h1 className="text-3xl font-bold text-[#193b35]">
              Notifications
            </h1>
            <p className="mt-2 text-gray-500">
              Stay updated with your group trips and planning activities.
            </p>
          </div>

          <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-[#e1eee7] text-[#174d42]">
            <Bell size={27} />
          </div>
        </div>

        {/* Summary */}
        <section className="mt-8 grid gap-4 sm:grid-cols-2">
          <div className="rounded-2xl border border-[#e8ece7] bg-white p-5">
            <p className="text-sm text-gray-500">Total Notifications</p>
            <h2 className="mt-2 text-3xl font-bold text-[#193b35]">
              {notifications.length}
            </h2>
          </div>

          <div className="rounded-2xl border border-[#e8ece7] bg-white p-5">
            <p className="text-sm text-gray-500">Unread Notifications</p>
            <h2 className="mt-2 text-3xl font-bold text-[#174d42]">
              {unreadCount}
            </h2>
          </div>
        </section>

        {/* Actions and filters */}
        <section className="mt-8 flex flex-wrap items-center justify-between gap-4">
          <div className="flex flex-wrap gap-2">
            {["All", "General", "Trip Updates", "Invitations", "Voting", "AI"].map(
              (item) => (
                <button
                  key={item}
                  type="button"
                  onClick={() => setFilter(item)}
                  className={`rounded-full px-4 py-2 text-sm font-medium transition ${
                    filter === item
                      ? "bg-[#174d42] !text-white"
                      : "border border-[#dce8df] bg-white text-gray-600 hover:bg-[#e1eee7]"
                  }`}
                >
                  {item}
                </button>
              )
            )}
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={markAllAsRead}
              disabled={unreadCount === 0}
              className="inline-flex items-center gap-2 rounded-xl border border-[#dce8df] bg-white px-4 py-2 text-sm font-semibold text-[#174d42] disabled:opacity-40"
            >
              <CheckCheck size={16} />
              Mark all read
            </button>

            <button
              type="button"
              onClick={clearAll}
              disabled={notifications.length === 0}
              className="inline-flex items-center gap-2 rounded-xl border border-red-100 bg-white px-4 py-2 text-sm font-semibold text-red-500 disabled:opacity-40"
            >
              <Trash2 size={16} />
              Clear all
            </button>
          </div>
        </section>

        {/* Notification list */}
        <section className="mt-5 overflow-hidden rounded-2xl border border-[#e8ece7] bg-white">
          {filteredNotifications.length === 0 ? (
            <div className="p-12 text-center">
              <Bell size={38} className="mx-auto text-[#75a995]" />
              <h2 className="mt-4 text-lg font-bold text-[#193b35]">
                No notifications
              </h2>
              <p className="mt-2 text-sm text-gray-500">
                You're all caught up. New updates will appear here.
              </p>
            </div>
          ) : (
            <div className="divide-y divide-gray-100">
              {filteredNotifications.map((notification) => {
                const Icon =
                  categoryIcons[notification.category] || Bell;

                return (
                  <div
                    key={notification.id}
                    className={`flex flex-wrap items-start gap-4 p-5 transition ${
                      notification.read ? "bg-white" : "bg-[#f5faf6]"
                    }`}
                  >
                    <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#e1eee7] text-[#174d42]">
                      <Icon size={21} />
                    </div>

                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <h3 className="font-bold text-[#193b35]">
                          {notification.title}
                        </h3>

                        {!notification.read && (
                          <span className="rounded-full bg-[#e1eee7] px-2 py-1 text-xs font-semibold text-[#174d42]">
                            New
                          </span>
                        )}
                      </div>

                      <p className="mt-1 text-sm leading-6 text-gray-600">
                        {notification.message}
                      </p>

                      <div className="mt-2 flex flex-wrap items-center gap-3 text-xs text-gray-400">
                        <span>{notification.category}</span>
                        <span>·</span>
                        <span>{formatDate(notification.date)}</span>
                      </div>
                    </div>

                    <div className="flex items-center gap-2">
                      {!notification.read && (
                        <button
                          type="button"
                          onClick={() => markAsRead(notification.id)}
                          className="rounded-lg px-3 py-2 text-xs font-semibold text-[#174d42] hover:bg-[#e1eee7]"
                        >
                          Mark read
                        </button>
                      )}

                      <button
                        type="button"
                        onClick={() =>
                          deleteNotification(notification.id)
                        }
                        aria-label="Delete notification"
                        className="rounded-lg p-2 text-red-500 hover:bg-red-50"
                      >
                        <Trash2 size={17} />
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </section>
      </main>
    </div>
  );
}
