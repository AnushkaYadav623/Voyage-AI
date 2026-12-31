
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  ArrowRight,
  Compass,
  Eye,
  EyeOff,
  LockKeyhole,
  Mail,
  Sparkles,
  UserRound,
} from "lucide-react";

import { registerUser } from "../services/authService";

export default function Register() {
  const navigate = useNavigate();

  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const handleRegister = async (
    e: React.FormEvent<HTMLFormElement>
  ) => {
    e.preventDefault();
    setError("");

    if (name.trim().length < 2) {
      setError("Please enter a valid name.");
      return;
    }

    if (password.length < 8) {
      setError("Password must contain at least 8 characters.");
      return;
    }

    if (password !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    try {
      setLoading(true);

      const result = await registerUser({
        name,
        email,
        password,
      });

      if(result.success){
        navigate("/login", {
          state: {
            message: "Your account was created successfully! Please sign in.",
          },
        });
      }
      
    } catch (err: unknown) {
      const message = (
        err as {
          response?: { data?: { message?: string } };
        }
      ).response?.data?.message;

      setError(message || "Registration failed. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="min-h-screen bg-[#f8f8f3] lg:grid lg:grid-cols-2">
      {/* Left: Registration form */}
      <section className="flex min-h-screen flex-col px-6 py-7 sm:px-12 lg:px-16 xl:px-24">
        <Link to="/" className="inline-flex w-fit items-center gap-2">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#174d42] text-white">
            <Compass size={23} />
          </span>
          <span className="text-xl font-bold tracking-tight text-[#193b35]">
            Voyage<span className="text-[#75a995]">AI</span>
          </span>
        </Link>

        <div className="flex flex-1 items-center justify-center py-10">
          <div className="w-full max-w-md">
            <div className="mb-7">
              <div className="mb-4 inline-flex items-center gap-2 rounded-full bg-[#e1eee7] px-3 py-1.5 text-xs font-semibold text-[#174d42]">
                <Sparkles size={14} />
                START YOUR JOURNEY
              </div>

              <h1 className="text-4xl font-bold tracking-tight text-[#193b35] sm:text-5xl">
                Let's get
                <br />
                <span className="text-[#75a995]">you started.</span>
              </h1>

              <p className="mt-3 text-sm leading-7 text-[#788780] sm:text-base">
                Create your account and start planning
                unforgettable group adventures.
              </p>
            </div>

            <form onSubmit={handleRegister} className="space-y-4">
              <div>
                <label
                  htmlFor="name"
                  className="mb-2 block text-sm font-semibold text-[#193b35]"
                >
                  Full name
                </label>

                <div className="relative">
                  <UserRound
                    size={18}
                    className="absolute left-4 top-1/2 -translate-y-1/2 text-[#8b9a91]"
                  />
                  <input
                    id="name"
                    type="text"
                    placeholder="Enter your full name"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    autoComplete="name"
                    minLength={2}
                    required
                    className="w-full rounded-xl border border-[#e2e9e2] bg-white py-3.5 pl-12 pr-4 text-sm text-[#193b35] outline-none transition placeholder:text-[#aab4ad] focus:border-[#75a995] focus:ring-4 focus:ring-[#75a995]/15"
                  />
                </div>
              </div>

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
                <label
                  htmlFor="password"
                  className="mb-2 block text-sm font-semibold text-[#193b35]"
                >
                  Password
                </label>

                <div className="relative">
                  <LockKeyhole
                    size={18}
                    className="absolute left-4 top-1/2 -translate-y-1/2 text-[#8b9a91]"
                  />
                  <input
                    id="password"
                    type={showPassword ? "text" : "password"}
                    placeholder="Minimum 8 characters"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    autoComplete="new-password"
                    minLength={8}
                    required
                    className="w-full rounded-xl border border-[#e2e9e2] bg-white py-3.5 pl-12 pr-12 text-sm text-[#193b35] outline-none transition placeholder:text-[#aab4ad] focus:border-[#75a995] focus:ring-4 focus:ring-[#75a995]/15"
                  />

                  <button
                    type="button"
                    onClick={() => setShowPassword(!showPassword)}
                    aria-label={
                      showPassword ? "Hide password" : "Show password"
                    }
                    className="absolute right-4 top-1/2 -translate-y-1/2 text-[#8b9a91] hover:text-[#174d42]"
                  >
                    {showPassword ? (
                      <EyeOff size={18} />
                    ) : (
                      <Eye size={18} />
                    )}
                  </button>
                </div>
              </div>

              <div>
                <label
                  htmlFor="confirmPassword"
                  className="mb-2 block text-sm font-semibold text-[#193b35]"
                >
                  Confirm password
                </label>

                <div className="relative">
                  <LockKeyhole
                    size={18}
                    className="absolute left-4 top-1/2 -translate-y-1/2 text-[#8b9a91]"
                  />
                  <input
                    id="confirmPassword"
                    type={showConfirmPassword ? "text" : "password"}
                    placeholder="Re-enter your password"
                    value={confirmPassword}
                    onChange={(e) => setConfirmPassword(e.target.value)}
                    autoComplete="new-password"
                    required
                    className="w-full rounded-xl border border-[#e2e9e2] bg-white py-3.5 pl-12 pr-12 text-sm text-[#193b35] outline-none transition placeholder:text-[#aab4ad] focus:border-[#75a995] focus:ring-4 focus:ring-[#75a995]/15"
                  />

                  <button
                    type="button"
                    onClick={() =>
                      setShowConfirmPassword(!showConfirmPassword)
                    }
                    aria-label={
                      showConfirmPassword
                        ? "Hide confirm password"
                        : "Show confirm password"
                    }
                    className="absolute right-4 top-1/2 -translate-y-1/2 text-[#8b9a91] hover:text-[#174d42]"
                  >
                    {showConfirmPassword ? (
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
                {loading ? "Creating your account..." : "Create account"}
                {!loading && (
                  <ArrowRight
                    size={18}
                    className="transition-transform group-hover:translate-x-1"
                  />
                )}
              </button>
            </form>

            <p className="mt-7 text-center text-sm text-[#788780]">
              Already have an account?{" "}
              <Link
                to="/login"
                className="font-bold text-[#174d42] underline-offset-4 hover:underline"
              >
                Sign in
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
          src="https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=1600&q=85"
          alt="Mountain peaks surrounded by beautiful nature"
          className="absolute inset-0 h-full w-full object-cover"
        />

        <div className="absolute inset-0 bg-gradient-to-t from-[#102c2b]/95 via-[#102c2b]/25 to-[#102c2b]/20" />

        <div className="absolute left-12 top-12 rounded-full border border-white/30 bg-white/10 px-4 py-2 text-xs font-medium tracking-widest text-white backdrop-blur-md">
          PLAN TOGETHER. GO FURTHER.
        </div>

        <div className="absolute bottom-16 left-12 right-12 xl:bottom-20 xl:left-16 xl:right-16">
          <div className="mb-5 flex items-center gap-2 text-[#d9f0e7]">
            <Sparkles size={18} />
            <span className="text-sm font-medium">
              Your people. Your plans. Your adventure.
            </span>
          </div>

          <h2 className="max-w-xl text-4xl font-bold leading-tight tracking-tight text-white xl:text-5xl">
            Great trips
            <br />
            begin with
            <br />
            <span className="text-[#b7ddc9]">great company.</span>
          </h2>

          <p className="mt-6 max-w-md text-base leading-7 text-white/75">
            Bring everyone together, discover destinations,
            vote on plans, and make every journey count.
          </p>
        </div>
      </section>
    </main>
  );
}
