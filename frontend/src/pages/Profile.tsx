
import { useEffect, useState } from "react";
import { useNavigate, Link } from "react-router-dom";
import {
  UserRound,
  Save,
  LogOut,
  ArrowLeft,
  ShieldCheck,
} from "lucide-react";

import { useAuth } from "../context/useAuth";
import { getApiErrorMessage } from "../services/api";
import { getMyProfile, updateMyProfile } from "../services/userService";

export default function Profile() {
  const { user, updateUser, logout } = useAuth();
  const navigate = useNavigate();

  const [name, setName] = useState(user?.name || "");
  const [profileImageUrl, setProfileImageUrl] = useState(user?.profileImageUrl || "");
  const [statusTag, setStatusTag] = useState(user?.statusTag || "");
  const [loadedUserId, setLoadedUserId] = useState<number | null>(null);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const userId = user?.id;
  const loading = Boolean(userId && loadedUserId !== userId);

  useEffect(() => {
    if (!userId) return;

    let active = true;
    getMyProfile()
      .then((profile) => {
        if (!active) return;
        setName(profile.name);
        setProfileImageUrl(profile.profileImageUrl || "");
        setStatusTag(profile.statusTag || "");
      })
      .catch((requestError: unknown) => {
        if (active) setError(getApiErrorMessage(requestError));
      })
      .finally(() => {
        if (active) setLoadedUserId(userId);
      });
    return () => { active = false; };
  }, [userId]);

  const handleSubmit = async (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();

    setMessage("");
    setError("");

    if (!name.trim()) {
      setError("Name is required.");
      return;
    }

    if (!user) {
      setError("User information not found. Please log in again.");
      return;
    }

    setSaving(true);
    try {
      const updatedProfile = await updateMyProfile({
        name: name.trim(),
        profileImageUrl: profileImageUrl.trim() || null,
        statusTag: statusTag.trim() || null,
      });
      updateUser({ ...user, ...updatedProfile });
      setMessage("Your profile has been updated successfully.");
    } catch (requestError: unknown) {
      setError(getApiErrorMessage(requestError));
    } finally {
      setSaving(false);
    }
  };

  const handleLogout = () => {
    logout();
    navigate("/login");
  };

  if (!user) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#f6f8f5]">
        <p className="text-gray-600">Please log in to view your profile.</p>
      </div>
    );
  }

  const initials = name
    .split(" ")
    .filter(Boolean)
    .map((part) => part[0])
    .join("")
    .slice(0, 2)
    .toUpperCase();

  return (
    <div className="min-h-screen bg-[#f6f8f5] px-5 py-10 md:px-10">
      <div className="mx-auto max-w-4xl">

        <Link
          to="/dashboard"
          className="mb-7 inline-flex items-center gap-2 text-sm font-semibold text-[#174d42] hover:text-emerald-700"
        >
          <ArrowLeft size={17} />
          Back to Dashboard
        </Link>

        <div className="overflow-hidden rounded-3xl border border-[#e8ece7] bg-white shadow-sm">

          {/* Header */}
          <div className="bg-[#174d42] px-7 py-9 text-white md:px-10">
            <h1 className="text-2xl font-bold md:text-3xl">
              My Profile
            </h1>
            <p className="mt-2 text-sm text-emerald-100">
              Manage your personal information and account.
            </p>
          </div>

          <div className="p-7 md:p-10">

            {/* User information */}
            <div className="mb-9 flex flex-col items-center gap-4 border-b border-gray-100 pb-8 sm:flex-row">
              <div className="flex h-20 w-20 items-center justify-center overflow-hidden rounded-full bg-[#e1eee7] text-2xl font-bold text-[#174d42]">
                {profileImageUrl ? (
                  <img
                    src={profileImageUrl}
                    alt="Profile"
                    className="h-full w-full object-cover"
                  />
                ) : (
                  initials || <UserRound size={32} />
                )}
              </div>

              <div className="text-center sm:text-left">
                <h2 className="text-xl font-bold text-[#193b35]">
                  {user.name}
                </h2>
                <p className="mt-1 text-sm text-gray-500">
                  {user.email}
                </p>
                {statusTag && <p className="mt-2 text-sm font-medium text-[#174d42]">{statusTag}</p>}
                <div className="mt-2 inline-flex items-center gap-1 rounded-full bg-[#e1eee7] px-3 py-1 text-xs font-semibold text-[#174d42]">
                  <ShieldCheck size={13} />
                  Voyage AI Member
                </div>
              </div>
            </div>

            {/* Edit profile */}
            <div>
              <h2 className="text-lg font-bold text-[#193b35]">
                Personal Information
              </h2>
              <p className="mt-1 text-sm text-gray-500">
                Update the details associated with your account.
              </p>

              {loading ? <p role="status" className="mt-6 text-sm text-gray-500">Loading your profile…</p> : <form onSubmit={handleSubmit} className="mt-6 space-y-5">

                <div>
                  <label className="mb-2 block text-sm font-semibold text-gray-700">
                    Full Name
                  </label>
                  <div className="relative">
                    <UserRound
                      size={18}
                      className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400"
                    />
                    <input
                      type="text"
                      value={name}
                      onChange={(e) => setName(e.target.value)}
                      placeholder="Enter your full name"
                      className="w-full rounded-xl border border-gray-200 py-3 pl-11 pr-4 text-sm outline-none transition focus:border-[#174d42] focus:ring-2 focus:ring-[#174d42]/10"
                    />
                  </div>
                </div>

                <p className="text-sm text-gray-500">Email address: {user.email}</p>

                <div>
                  <label className="mb-2 block text-sm font-semibold text-gray-700">Profile picture URL</label>
                  <input type="url" value={profileImageUrl} onChange={(event) => setProfileImageUrl(event.target.value)} placeholder="https://example.com/photo.jpg" className="w-full rounded-xl border border-gray-200 px-4 py-3 text-sm outline-none transition focus:border-[#174d42] focus:ring-2 focus:ring-[#174d42]/10" />
                </div>

                <div>
                  <label className="mb-2 block text-sm font-semibold text-gray-700">Fun status tag</label>
                  <input type="text" maxLength={48} value={statusTag} onChange={(event) => setStatusTag(event.target.value)} placeholder="Ready to roam" className="w-full rounded-xl border border-gray-200 px-4 py-3 text-sm outline-none transition focus:border-[#174d42] focus:ring-2 focus:ring-[#174d42]/10" />
                </div>

                {error && (
                  <p className="rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-700">
                    {error}
                  </p>
                )}

                {message && (
                  <p className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm text-emerald-700">
                    {message}
                  </p>
                )}

                <button
                  type="submit"
                  disabled={saving}
                  className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#174d42] px-6 py-3 text-sm font-semibold text-white transition hover:bg-[#10372f] disabled:opacity-60"
                >
                  <Save size={17} />
                  {saving ? "Saving…" : "Save Changes"}
                </button>
              </form>}
            </div>

            {/* Account actions */}
            <div className="mt-10 border-t border-gray-100 pt-8">
              <h2 className="text-lg font-bold text-[#193b35]">
                Account Actions
              </h2>
              <p className="mt-1 text-sm text-gray-500">
                Sign out of your Voyage AI account.
              </p>

              <button
                type="button"
                onClick={handleLogout}
                className="mt-5 inline-flex items-center gap-2 rounded-xl border border-red-200 bg-white px-5 py-3 text-sm font-semibold text-red-600 transition hover:bg-red-50"
              >
                <LogOut size={17} />
                Logout
              </button>
            </div>

          </div>
        </div>
      </div>
    </div>
  );
}
