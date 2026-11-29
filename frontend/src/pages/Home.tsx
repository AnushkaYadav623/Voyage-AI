
import { Link } from "react-router-dom";
import Navbar from "../components/Navbar";

import {
  ArrowRight,
  ArrowUpRight,
  Sparkles,
  Users,
  Vote,
  MapPin,
  Wallet,
  Compass,
  CalendarDays,
  CheckCircle2,
  Globe2,
} from "lucide-react";

const features = [
  {
    icon: Users,
    title: "Collaborative Planning",
    description:
      "Bring your friends together, share ideas and plan your next adventure in one place.",
    color: "bg-blue-50 text-blue-700",
  },
  {
    icon: Sparkles,
    title: "AI Recommendations",
    description:
      "Discover destinations and experiences selected around your group's preferences.",
    color: "bg-purple-50 text-purple-700",
  },
  {
    icon: Vote,
    title: "Smart Group Voting",
    description:
      "Let everyone have a voice. Vote on destinations, hotels and exciting activities.",
    color: "bg-orange-50 text-orange-700",
  },
  {
    icon: MapPin,
    title: "AI-Powered Itinerary",
    description:
      "Turn your group's decisions into an organized day-by-day travel plan.",
    color: "bg-emerald-50 text-emerald-700",
  },
  {
    icon: Wallet,
    title: "Shared Expenses",
    description:
      "Track trip expenses, split costs and understand who owes whom.",
    color: "bg-rose-50 text-rose-700",
  },
  {
    icon: Compass,
    title: "One Shared Workspace",
    description:
      "Keep your plans, group decisions and travel details together.",
    color: "bg-amber-50 text-amber-700",
  },
];

const steps = [
  {
    number: "01",
    icon: Users,
    title: "Create your group",
    description:
      "Start a trip, invite your friends and bring everyone into one shared space.",
  },
  {
    number: "02",
    icon: Sparkles,
    title: "Discover and decide",
    description:
      "Share budgets and preferences. Let AI suggest destinations and help your group decide.",
  },
  {
    number: "03",
    icon: Globe2,
    title: "Travel together",
    description:
      "Get your itinerary, organize expenses and enjoy the adventure together.",
  },
];

export default function Home() {
  return (
    <div className="min-h-screen overflow-hidden bg-[#f8f8f3]">

      <Navbar />

      {/* HERO SECTION */}
      <section className="hero-section">
        <div className="mx-auto grid max-w-7xl items-center gap-12 px-5 py-16 md:px-8 md:py-24 lg:grid-cols-2">

          {/* Hero content */}
          <div className="fade-up">
            <div className="eyebrow">
              <Sparkles size={14} />
              THE SMARTER WAY TO TRAVEL TOGETHER
            </div>

            <h1 className="mt-7 text-5xl font-extrabold leading-[1.12] tracking-tight text-[#193b35] sm:text-6xl lg:text-[68px]">
              Better trips.
              <br />
              <span className="gradient-text">
                Together.
              </span>
            </h1>

            <p className="mt-7 max-w-xl text-base leading-8 text-[#74827a] md:text-lg">
              Group travel should be about making memories,
              not managing endless group chats. Bring your
              friends together and let AI help plan the
              perfect adventure.
            </p>

            <div className="mt-9 flex flex-wrap gap-4">
              <Link to="/register" className="btn-primary">
                Start Planning
                <ArrowRight size={17} />
              </Link>

              <a href="#how-it-works" className="btn-secondary">
                Explore How It Works
              </a>
            </div>

            {/* Small trust indicators */}
            <div className="mt-10 flex flex-wrap items-center gap-x-6 gap-y-3 text-sm text-[#788780]">
              <span className="flex items-center gap-2">
                <CheckCircle2 size={16} className="text-[#43866d]" />
                Plan together
              </span>

              <span className="flex items-center gap-2">
                <CheckCircle2 size={16} className="text-[#43866d]" />
                AI-powered ideas
              </span>

              <span className="flex items-center gap-2">
                <CheckCircle2 size={16} className="text-[#43866d]" />
                One shared plan
              </span>
            </div>
          </div>

          {/* Hero image */}
          <div className="relative fade-up-delay">

            <div className="relative">
              <img
                src="https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=1200&q=85"
                alt="Beautiful mountain landscape"
                className="hero-image"
              />

              <div className="hero-image-overlay" />

              <div className="absolute bottom-7 left-7 text-white">
                <p className="text-xs font-semibold uppercase tracking-[2px] text-white/75">
                  FIND YOUR NEXT ADVENTURE
                </p>

                <h2 className="mt-2 text-2xl font-bold md:text-3xl">
                  The world is better together.
                </h2>
              </div>
            </div>

            {/* Floating AI card */}
            <div className="float-animation absolute -left-4 top-12 max-w-[205px] rounded-2xl border border-white/70 bg-white/90 p-4 shadow-xl backdrop-blur-xl md:-left-9">
              <div className="flex items-center gap-2">
                <div className="rounded-lg bg-[#e5f1e8] p-2 text-[#24634f]">
                  <Sparkles size={17} />
                </div>

                <span className="text-xs font-bold text-[#193b35]">
                  Voyage AI
                </span>
              </div>

              <p className="mt-3 text-xs leading-5 text-[#74827a]">
                Your group preferences are coming together.
                Let's find the perfect destination!
              </p>
            </div>

            {/* Floating trip card */}
            <div className="absolute -bottom-7 right-4 rounded-2xl border border-white bg-white p-4 shadow-xl md:right-8">
              <div className="flex items-center gap-3">
                <div className="rounded-xl bg-[#e7f1e9] p-3 text-[#24634f]">
                  <CalendarDays size={22} />
                </div>

                <div>
                  <p className="text-xs text-[#89958d]">
                    Your next adventure
                  </p>

                  <p className="text-sm font-bold text-[#193b35]">
                    Starts with a plan
                  </p>
                </div>
              </div>
            </div>

          </div>
        </div>
      </section>

      {/* FEATURES SECTION */}
      <section id="features" className="px-5 py-24 md:px-8">
        <div className="mx-auto max-w-7xl">

          <div className="mx-auto max-w-2xl text-center">
            <div className="eyebrow mx-auto">
              EVERYTHING IN ONE PLACE
            </div>

            <h2 className="mt-6 text-3xl font-extrabold tracking-tight text-[#193b35] md:text-5xl">
              Group travel,
              <span className="gradient-text"> simplified.</span>
            </h2>

            <p className="mt-5 leading-7 text-[#788780]">
              From the first idea to the final itinerary,
              everything your group needs to plan a memorable
              journey is right here.
            </p>
          </div>

          <div className="mt-14 grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {features.map((feature) => {
              const Icon = feature.icon;

              return (
                <div
                  key={feature.title}
                  className="feature-card group"
                >
                  <div className={`feature-icon ${feature.color}`}>
                    <Icon size={23} />
                  </div>

                  <h3 className="mt-6 text-lg font-bold text-[#193b35]">
                    {feature.title}
                  </h3>

                  <p className="mt-3 text-sm leading-7 text-[#788780]">
                    {feature.description}
                  </p>

                  <div className="mt-5 flex items-center gap-2 text-sm font-semibold text-[#24634f] opacity-0 transition-all group-hover:translate-x-1 group-hover:opacity-100">
                    Discover more
                    <ArrowUpRight size={16} />
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* HOW IT WORKS */}
      <section
        id="how-it-works"
        className="bg-[#edf3ec] px-5 py-24 md:px-8"
      >
        <div className="mx-auto max-w-7xl">

          <div className="text-center">
            <div className="eyebrow mx-auto">
              SIMPLE FROM START TO FINISH
            </div>

            <h2 className="mt-6 text-3xl font-extrabold text-[#193b35] md:text-5xl">
              Three steps.
              <span className="gradient-text"> One great trip.</span>
            </h2>

            <p className="mx-auto mt-5 max-w-xl leading-7 text-[#788780]">
              No complicated spreadsheets. No endless
              conversations. Just a smarter way to plan
              together.
            </p>
          </div>

          <div className="mt-16 grid gap-10 md:grid-cols-3">
            {steps.map((step) => {
              const Icon = step.icon;

              return (
                <div key={step.number} className="relative">
                  <div className="flex items-center gap-4">
                    <div className="step-number">
                      {step.number}
                    </div>

                    <Icon size={23} className="text-[#43866d]" />
                  </div>

                  <h3 className="mt-7 text-xl font-bold text-[#193b35]">
                    {step.title}
                  </h3>

                  <p className="mt-3 text-sm leading-7 text-[#788780]">
                    {step.description}
                  </p>
                </div>
              );
            })}
          </div>

        </div>
      </section>

      {/* ABOUT / CTA */}
      <section id="about" className="px-5 py-24 md:px-8">
        <div className="relative mx-auto max-w-7xl overflow-hidden rounded-[28px] bg-[#123d34] px-7 py-16 text-center md:px-16 md:py-20">

          <div className="pointer-events-none absolute -right-20 -top-28 h-72 w-72 rounded-full bg-[#75a995]/20 blur-3xl" />

          <div className="pointer-events-none absolute -bottom-28 -left-20 h-72 w-72 rounded-full bg-[#75a995]/15 blur-3xl" />

          <div className="relative z-10 mx-auto max-w-2xl">
            <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl border border-white/20 bg-white/10 text-white">
              <Compass size={28} />
            </div>

            <h2 className="mt-7 text-3xl font-extrabold leading-tight text-white md:text-5xl">
              Your next adventure
              <br />
              starts with your group.
            </h2>

            <p className="mt-6 leading-7 text-white/65">
              Get everyone together, discover new places
              and turn your travel ideas into memories.
            </p>

            <Link
              to="/register"
              className="mt-9 inline-flex items-center gap-2 rounded-xl bg-[#e3f0e5] px-7 py-4 text-sm font-bold text-[#174d42] transition hover:-translate-y-1 hover:bg-white"
            >
              Create Your Free Account
              <ArrowRight size={17} />
            </Link>
          </div>
        </div>
      </section>

      {/* FOOTER */}
      <footer className="border-t border-[#e5eae4] bg-[#f2f4ed] px-5 py-10 md:px-8">
        <div className="mx-auto flex max-w-7xl flex-col items-center justify-between gap-5 md:flex-row">

          <Link to="/" className="flex items-center gap-2">
            <Compass size={23} className="text-[#24634f]" />

            <span className="text-lg font-extrabold text-[#193b35]">
              Voyage<span className="text-[#75a995]">AI</span>
            </span>
          </Link>

          <p className="text-center text-xs text-[#89958d]">
            Making group travel simpler, smarter and better.
          </p>

          <p className="text-xs text-[#89958d]">
            © {new Date().getFullYear()} Voyage AI. All rights reserved.
          </p>

        </div>
      </footer>

    </div>
  );
}
