import { useEffect, useRef, useState, type KeyboardEvent as ReactKeyboardEvent } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import {
  ArrowUpRight,
  Bell,
  ChevronDown,
  Compass,
  LayoutDashboard,
  LogOut,
  Menu,
  Receipt,
  UserRound,
  Vote,
  X,
} from "lucide-react";
import { useAuth } from "../context/useAuth";
import { getApiErrorMessage } from "../services/api";
import {
  getNotifications,
  getUnreadNotificationCount,
  markNotificationRead,
} from "../services/collaborationService";
import { getNotificationNavigationPath } from "../utils/notificationNavigation";
import type { TripNotification, User } from "../types";

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const navRef = useRef<HTMLElement>(null);
  const [menuOpen, setMenuOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [notifications, setNotifications] = useState<TripNotification[]>([]);
  const [notificationError, setNotificationError] = useState("");
  const [markingNotificationId, setMarkingNotificationId] = useState<number | null>(null);

  useEffect(() => {
    if (!user?.id) return;

    let active = true;
    const refresh = async () => {
      try {
        const [count, unread] = await Promise.all([
          getUnreadNotificationCount(),
          getNotifications(true),
        ]);
        if (!active) return;
        setUnreadCount(count);
        setNotifications(unread);
        setNotificationError("");
      } catch (requestError: unknown) {
        if (active) setNotificationError(getApiErrorMessage(requestError));
      }
    };

    void refresh();
    const intervalId = window.setInterval(() => { void refresh(); }, 30_000);
    const handleVisibilityChange = () => {
      if (document.visibilityState === "visible") void refresh();
    };
    window.addEventListener("focus", refresh);
    document.addEventListener("visibilitychange", handleVisibilityChange);
    return () => {
      active = false;
      window.clearInterval(intervalId);
      window.removeEventListener("focus", refresh);
      document.removeEventListener("visibilitychange", handleVisibilityChange);
    };
  }, [user?.id, location.pathname]);

  useEffect(() => {
    const closeMenus = (event: PointerEvent) => {
      if (event.target instanceof Node && !navRef.current?.contains(event.target)) {
        setMenuOpen(false);
        setProfileOpen(false);
        setNotificationsOpen(false);
      }
    };
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setMenuOpen(false);
        setProfileOpen(false);
        setNotificationsOpen(false);
      }
    };
    document.addEventListener("pointerdown", closeMenus);
    document.addEventListener("keydown", closeOnEscape);
    return () => {
      document.removeEventListener("pointerdown", closeMenus);
      document.removeEventListener("keydown", closeOnEscape);
    };
  }, []);

  const closeMenus = () => {
    setMenuOpen(false);
    setProfileOpen(false);
    setNotificationsOpen(false);
  };

  const handleLogout = () => {
    logout();
    closeMenus();
    navigate("/login");
  };

  const openNotification = async (notification: TripNotification) => {
    if (markingNotificationId === notification.id) return;
    setNotificationError("");
    setMarkingNotificationId(notification.id);
    try {
      if (!notification.isRead) {
        await markNotificationRead(notification.id);
        setNotifications((current) => current.filter((item) => item.id !== notification.id));
        setUnreadCount((current) => Math.max(0, current - 1));
      }
      closeMenus();
      navigate(getNotificationNavigationPath(notification) ?? "/notifications");
    } catch (requestError: unknown) {
      setNotificationError(getApiErrorMessage(requestError));
    } finally {
      setMarkingNotificationId(null);
    }
  };

  const handleNotificationKeyDown = (
    event: ReactKeyboardEvent<HTMLDivElement>,
    notification: TripNotification,
  ) => {
    if (event.key === "Enter" || event.key === " ") {
      event.preventDefault();
      void openNotification(notification);
    }
  };

  return (
    <nav ref={navRef} className="site-navbar">
      <div className="navbar-inner mx-auto flex max-w-7xl items-center justify-between px-5 py-3 md:px-8">
        <Link
          to={user ? "/dashboard" : "/"}
          onClick={closeMenus}
          className="flex shrink-0 items-center gap-2.5"
          aria-label="Voyage AI home"
        >
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#174d42] text-white shadow-sm">
            <Compass size={22} />
          </div>
          <div>
            <span className="block text-lg font-extrabold tracking-tight text-[#193b35]">
              Voyage<span className="text-[#75a995]">AI</span>
            </span>
            <span className="block text-[9px] font-semibold uppercase tracking-[2px] text-[#89958d]">
              Travel together
            </span>
          </div>
        </Link>

        {!user && (
          <div className="hidden items-center gap-8 md:flex">
            <a href="/#features" className="nav-link">Features</a>
            <a href="/#how-it-works" className="nav-link">How it works</a>
            <a href="/#about" className="nav-link">About</a>
          </div>
        )}

        <div className="flex items-center gap-2 md:gap-3">
          {user ? (
            <>
              <Link to="/dashboard" onClick={closeMenus} className="nav-link hidden items-center gap-2 rounded-xl px-3 py-2 md:inline-flex">
                <LayoutDashboard size={16} />Dashboard
              </Link>

              <div className="navbar-menu-wrap">
                <button
                  type="button"
                  className="navbar-icon-button"
                  aria-label={`Notifications${unreadCount ? `, ${unreadCount} unread` : ""}`}
                  aria-expanded={notificationsOpen}
                  onClick={() => {
                    setNotificationsOpen((open) => !open);
                    setProfileOpen(false);
                  }}
                >
                  <Bell size={19} />
                  {unreadCount > 0 && <span className="navbar-notification-count">{unreadCount > 99 ? "99+" : unreadCount}</span>}
                </button>
                {notificationsOpen && (
                  <div className="navbar-popover navbar-notifications" role="dialog" aria-label="Recent notifications">
                    <div className="flex items-center justify-between border-b border-[#edf0eb] px-4 py-3">
                      <div>
                        <h2 className="text-sm font-bold text-[#193b35]">Trip activity</h2>
                        <p className="mt-0.5 text-xs text-gray-500">{unreadCount} unread</p>
                      </div>
                      <span className="rounded-full bg-[#e1eee7] px-2.5 py-1 text-[11px] font-semibold text-[#174d42]">Live updates</span>
                    </div>
                    {notificationError ? (
                      <p role="alert" className="m-4 rounded-lg bg-red-50 p-3 text-xs text-red-700">{notificationError}</p>
                    ) : notifications.length === 0 ? (
                      <p className="px-4 py-7 text-center text-sm text-gray-500">You’re all caught up.</p>
                    ) : (
                      <ul className="max-h-80 divide-y divide-[#edf0eb] overflow-y-auto">
                        {notifications.slice(0, 5).map((notification) => (
                          <li key={notification.id}>
                            <div
                              role="button"
                              tabIndex={0}
                              aria-label={`Open notification: ${notification.message}`}
                              aria-busy={markingNotificationId === notification.id}
                              onClick={() => void openNotification(notification)}
                              onKeyDown={(event) => handleNotificationKeyDown(event, notification)}
                              className="flex cursor-pointer gap-3 px-4 py-3 transition hover:bg-[#f5faf6] active:scale-[0.99] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-[-2px] focus-visible:outline-[#75a995]"
                            >
                            <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-[#edf5ef] text-[#174d42]">
                              {notification.notificationType.includes("POLL") ? <Vote size={15} /> :
                                notification.notificationType.includes("EXPENSE") ? <Receipt size={15} /> : <Bell size={15} />}
                            </span>
                            <div className="min-w-0">
                              <p className="text-[11px] font-bold uppercase tracking-wide text-[#688276]">
                                {formatNotificationType(notification.notificationType)}
                              </p>
                              <p className="mt-0.5 text-sm leading-5 text-[#3d5148]">{notification.message}</p>
                            </div>
                            </div>
                          </li>
                        ))}
                      </ul>
                    )}
                    <Link
                      to="/notifications"
                      onClick={closeMenus}
                      className="block border-t border-[#edf0eb] px-4 py-3 text-center text-sm font-semibold text-[#174d42] hover:bg-[#f5faf6]"
                    >
                      View all notifications
                    </Link>
                  </div>
                )}
              </div>

              <div className="navbar-menu-wrap hidden md:block">
                <button
                  type="button"
                  className="navbar-profile-button"
                  aria-expanded={profileOpen}
                  aria-label={`Profile menu for ${user.name}`}
                  onClick={() => {
                    setProfileOpen((open) => !open);
                    setNotificationsOpen(false);
                  }}
                >
                  <ProfileAvatar user={user} />
                  <span className="navbar-profile-copy">
                    <span className="navbar-profile-name">{user.name}</span>
                    {user.statusTag && <span className="navbar-profile-tag">{user.statusTag}</span>}
                  </span>
                  <ChevronDown size={15} className={`transition-transform ${profileOpen ? "rotate-180" : ""}`} />
                </button>
                {profileOpen && (
                  <div className="navbar-popover navbar-profile-menu">
                    <div className="flex items-center gap-3 border-b border-[#edf0eb] px-4 py-4">
                      <ProfileAvatar user={user} large />
                      <div className="min-w-0">
                        <p className="truncate text-sm font-bold text-[#193b35]">{user.name}</p>
                        <p className="truncate text-xs text-gray-500">{user.email}</p>
                        {user.statusTag && <span className="mt-2 inline-flex max-w-full rounded-full bg-[#e1eee7] px-2.5 py-1 text-xs font-semibold text-[#174d42]">{user.statusTag}</span>}
                      </div>
                    </div>
                    <Link to="/profile" onClick={closeMenus} className="navbar-menu-link">
                      <UserRound size={16} />Update profile
                    </Link>
                    <button type="button" onClick={handleLogout} className="navbar-menu-link w-full text-left text-rose-700">
                      <LogOut size={16} />Sign out
                    </button>
                  </div>
                )}
              </div>

              <button
                type="button"
                aria-label={menuOpen ? "Close menu" : "Open menu"}
                aria-expanded={menuOpen}
                onClick={() => setMenuOpen((open) => !open)}
                className="navbar-mobile-toggle md:hidden"
              >
                {menuOpen ? <X size={21} /> : <Menu size={21} />}
              </button>
            </>
          ) : (
            <div className="flex items-center gap-4">
              <Link to="/login" className="nav-link">Login</Link>
              <Link to="/register" className="btn-primary">Get Started<ArrowUpRight size={16} /></Link>
            </div>
          )}
        </div>
      </div>

      {user && menuOpen && (
        <div className="navbar-mobile-panel md:hidden">
          <div className="flex items-center gap-3 border-b border-[#e8ece7] pb-4">
            <ProfileAvatar user={user} large />
            <div className="min-w-0">
              <p className="truncate font-semibold text-[#193b35]">{user.name}</p>
              {user.statusTag && <span className="mt-1 inline-block max-w-full truncate rounded-full bg-[#e1eee7] px-2.5 py-1 text-xs font-semibold text-[#174d42]">{user.statusTag}</span>}
            </div>
          </div>
          <Link to="/dashboard" onClick={closeMenus} className="navbar-mobile-link"><LayoutDashboard size={17} />Dashboard</Link>
          <Link to="/notifications" onClick={closeMenus} className="navbar-mobile-link"><Bell size={17} />Notifications{unreadCount > 0 && <span className="ml-auto rounded-full bg-[#174d42] px-2 py-0.5 text-xs text-white">{unreadCount}</span>}</Link>
          <Link to="/profile" onClick={closeMenus} className="navbar-mobile-link"><UserRound size={17} />Update profile</Link>
          <button type="button" onClick={handleLogout} className="navbar-mobile-link text-left text-rose-700"><LogOut size={17} />Sign out</button>
        </div>
      )}
    </nav>
  );
}

function ProfileAvatar({ user, large = false }: { user: User; large?: boolean }) {
  const [failedImageUrl, setFailedImageUrl] = useState<string | null>(null);
  const imageUrl = user.profileImageUrl;
  const initials = user.name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join("")
    .toUpperCase();
  return (
    <span className={`navbar-avatar ${large ? "navbar-avatar-large" : ""}`}>
      {imageUrl && failedImageUrl !== imageUrl ? (
        <img src={imageUrl} alt="" onError={() => setFailedImageUrl(imageUrl)} className="h-full w-full object-cover" />
      ) : (
        initials || <UserRound size={large ? 19 : 16} />
      )}
    </span>
  );
}

function formatNotificationType(type: string) {
  if (type === "POLL_CREATED") return "New poll";
  if (type === "EXPENSE_ADDED") return "New expense";
  return type.toLowerCase().replace(/_/g, " ").replace(/^\w/, (letter) => letter.toUpperCase());
}
