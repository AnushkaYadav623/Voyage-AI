
import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import {
  ArrowRight,
  Compass,
  Eye,
  EyeOff,
  LockKeyhole,
  Mail,
  Sparkles,
} from "lucide-react";

import { loginUser } from "../services/authService";
import { useAuth } from "../context/AuthContext";
import type { User } from "../types";

export default function Login() {
  const navigate = useNavigate();
  const location = useLocation();
  const { login } = useAuth();

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const successMessage = (
    location.state as { message?: string } | null
  )?.message;

  const handleLogin = async (
    e: React.FormEvent<HTMLFormElement>
  ) => {
    e.preventDefault();
    setError("");

    try {
      setLoading(true);

      const result = await loginUser({
        email,
        password,
      });

      const authData = result.data;

      login(authData.token, authData.user);
      navigate("/dashboard");
    } catch (err: unknown) {
      const message = (
        err as {
          response?: { data?: { message?: string } };
        }
      ).response?.data?.message;

      setError(message || "Invalid email or password.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="min-h-screen bg-[#f8f8f3] lg:grid lg:grid-cols-2">
      {/* Left: Login form */}
      <section className="flex min-h-screen flex-col px-6 py-7 sm:px-12 lg:px-16 xl:px-24">
        <Link to="/" className="inline-flex w-fit items-center gap-2">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#174d42] text-white">
            <Compass size={23} />
          </span>
          <span className="text-xl font-bold tracking-tight text-[#193b35]">
            Voyage<span className="text-[#75a995]">AI</span>
          </span>
        </Link>

        <div className="flex flex-1 items-center justify-center py-12">
          <div className="w-full max-w-md">
            <div className="mb-8">
              <div className="mb-5 inline-flex items-center gap-2 rounded-full bg-[#e1eee7] px-3 py-1.5 text-xs font-semibold text-[#174d42]">
                <Sparkles size={14} />
                YOUR NEXT ADVENTURE STARTS HERE
              </div>

              <h1 className="text-4xl font-bold tracking-tight text-[#193b35] sm:text-5xl">
                Welcome
                <br />
                <span className="text-[#75a995]">back.</span>
              </h1>

              <p className="mt-4 text-sm leading-7 text-[#788780] sm:text-base">
                Your next great journey is just a login away.
                Sign in to continue planning with your group.
              </p>
            </div>

            {successMessage && (
              <div
                role="status"
                className="mb-5 rounded-xl border border-green-200 bg-green-50 px-4 py-3 text-sm text-green-800"
              >
                {successMessage}
              </div>
            )}

            <form onSubmit={handleLogin} className="space-y-5">
              <div>
                <label
                  htmlFor="email"
                  className="mb-2 block text-sm font-semibold text-[#193b35]"
                >
                  Email address
                </label>

                <div className="relative">
                  <Mail
                    size={18}
                    className="absolute left-4 top-1/2 -translate-y-1/2 text-[#8b9a91]"
                  />
                  <input
                    id="email"
                    type="email"
                    placeholder="you@example.com"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    autoComplete="email"
                    required
                    className="w-full rounded-xl border border-[#e2e9e2] bg-white py-3.5 pl-12 pr-4 text-sm text-[#193b35] outline-none transition placeholder:text-[#aab4ad] focus:border-[#75a995] focus:ring-4 focus:ring-[#75a995]/15"
                  />
                </div>
              </div>

              <div>
                <div className="mb-2 flex items-center justify-between">
                  <label
                    htmlFor="password"
                    className="block text-sm font-semibold text-[#193b35]"
                  >
                    Password
                  </label>
                </div>

                <div className="relative">
                  <LockKeyhole
                    size={18}
                    className="absolute left-4 top-1/2 -translate-y-1/2 text-[#8b9a91]"
                  />
                  <input
                    id="password"
                    type={showPassword ? "text" : "password"}
                    placeholder="Enter your password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    autoComplete="current-password"
                    required
                    className="w-full rounded-xl border border-[#e2e9e2] bg-white py-3.5 pl-12 pr-12 text-sm text-[#193b35] outline-none transition placeholder:text-[#aab4ad] focus:border-[#75a995] focus:ring-4 focus:ring-[#75a995]/15"
                  />

                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    aria-label={
                      showPassword ? "Hide password" : "Show password"
                    }
                    className="absolute right-4 top-1/2 -translate-y-1/2 text-[#8b9a91] transition hover:text-[#174d42]"
                  >
                    {showPassword ? (
                      <EyeOff size={18} />
                    ) : (
                      <Eye size={18} />
                    )}
                  </button>
                </div>
              </div>

              {error && (
                <p
                  role="alert"
                  className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-600"
                >
                  {error}
                </p>
              )}

              <button
                type="submit"
                disabled={loading}
                className="group flex w-full items-center justify-center gap-2 rounded-xl bg-[#174d42] px-5 py-4 text-sm font-semibold text-white shadow-lg shadow-[#174d42]/15 transition duration-300 hover:-translate-y-0.5 hover:bg-[#10372f] hover:shadow-xl disabled:cursor-not-allowed disabled:opacity-60"
              >
                {loading ? "Signing in..." : "Sign in to Voyage AI"}
                {!loading && (
                  <ArrowRight
                    size={18}
                    className="transition-transform group-hover:translate-x-1"
                  />
                )}
              </button>
            </form>

            <p className="mt-8 text-center text-sm text-[#788780]">
              New to Voyage AI?{" "}
              <Link
                to="/register"
                className="font-bold text-[#174d42] underline-offset-4 hover:underline"
              >
                Create an account
              </Link>
            </p>
          </div>
        </div>

        <p className="text-center text-xs text-[#9aa59e]">
          © {new Date().getFullYear()} Voyage AI. Explore together.
        </p>
      </section>

      {/* Right: Travel visual */}
      <section className="relative hidden min-h-screen overflow-hidden bg-[#10372f] lg:block">
        <img
          src="https://images.unsplash.com/photo-1470770841072-f978cf4d019e?w=1600&q=85"
          alt="Beautiful mountain lake surrounded by green mountains"
          className="absolute inset-0 h-full w-full object-cover"
        />

        <div className="absolute inset-0 bg-gradient-to-t from-[#102c2b]/95 via-[#102c2b]/25 to-[#102c2b]/20" />

        <div className="absolute left-12 top-12 rounded-full border border-white/30 bg-white/10 px-4 py-2 text-xs font-medium tracking-widest text-white backdrop-blur-md">
          DISCOVER MORE. TRAVEL TOGETHER.
        </div>

        <div className="absolute bottom-16 left-12 right-12 xl:bottom-20 xl:left-16 xl:right-16">
          <div className="mb-5 flex items-center gap-2 text-[#d9f0e7]">
            <Sparkles size={18} />
            <span className="text-sm font-medium">
              Every journey is better together
            </span>
          </div>

          <h2 className="max-w-xl text-4xl font-bold leading-tight tracking-tight text-white xl:text-5xl">
            Less planning stress.
            <br />
            More unforgettable
            <br />
            <span className="text-[#b7ddc9]">memories.</span>
          </h2>

          <p className="mt-6 max-w-md text-base leading-7 text-white/75">
            Bring your friends, share your ideas, and let Voyage AI
            help turn your group travel dreams into reality.
          </p>
        </div>
      </section>
    </main>
  );
}
