
import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  Compass,
  Menu,
  X,
  ArrowUpRight,
  LayoutDashboard,
  LogOut,
  UserRound,
  Bell,
} from "lucide-react";
import { useAuth } from "../context/useAuth";

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);

  const closeMenu = () => setMenuOpen(false);
  const handleLogout = () => {
    logout();
    closeMenu();
    navigate("/login");
  };

  return (
    <nav className="site-navbar">
      <div className="mx-auto flex max-w-7xl items-center justify-between px-5 py-4 md:px-8">

        {/* Logo */}
        <Link
          to="/"
          onClick={closeMenu}
          className="flex items-center gap-2.5"
        >
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#174d42] text-white shadow-md">
            <Compass size={23} />
          </div>

          <div>
            <span className="block text-xl font-extrabold tracking-tight text-[#193b35]">
              Voyage<span className="text-[#75a995]">AI</span>
            </span>
            <span className="block text-[9px] font-semibold uppercase tracking-[2px] text-[#89958d]">
              Travel together
            </span>
          </div>
        </Link>

        {/* Desktop navigation */}
        <div className="hidden items-center gap-9 md:flex">
          <a href="/#features" className="nav-link">
            Features
          </a>

          <a href="/#how-it-works" className="nav-link">
            How it works
          </a>

          <a href="/#about" className="nav-link">
            About
          </a>
        </div>

        {/* Desktop actions */}
        <div className="hidden items-center gap-5 md:flex">
          {user ? (
            <>
              <Link to="/dashboard" className="nav-link inline-flex items-center gap-2"><LayoutDashboard size={16} />Dashboard</Link>
              <Link to="/notifications" className="nav-link inline-flex items-center gap-2"><Bell size={16} />Notifications</Link>
              <Link to="/profile" className="nav-link inline-flex items-center gap-2"><UserRound size={16} />{user.name}</Link>
              <button type="button" onClick={handleLogout} className="nav-link inline-flex items-center gap-2"><LogOut size={16} />Logout</button>
            </>
          ) : (
            <>
              <Link to="/login" className="nav-link">Login</Link>
              <Link to="/register" className="btn-primary">Get Started<ArrowUpRight size={16} /></Link>
            </>
          )}
        </div>

        {/* Mobile menu button */}
        <button
          type="button"
          aria-label={menuOpen ? "Close menu" : "Open menu"}
          aria-expanded={menuOpen}
          onClick={() => setMenuOpen(!menuOpen)}
          className="rounded-lg border border-[#e3e9e3] p-2 text-[#174d42] md:hidden"
        >
          {menuOpen ? <X size={22} /> : <Menu size={22} />}
        </button>
      </div>

      {/* Mobile navigation */}
      {menuOpen && (
        <div className="border-t border-[#e8ece7] bg-[#f8f8f3] px-5 py-5 md:hidden">
          <div className="flex flex-col gap-5">
            <a
              href="/#features"
              onClick={closeMenu}
              className="nav-link"
            >
              Features
            </a>

            <a
              href="/#how-it-works"
              onClick={closeMenu}
              className="nav-link"
            >
              How it works
            </a>

            <a
              href="/#about"
              onClick={closeMenu}
              className="nav-link"
            >
              About
            </a>

            {user ? (
              <>
                <Link to="/dashboard" onClick={closeMenu} className="nav-link">Dashboard</Link>
                <Link to="/notifications" onClick={closeMenu} className="nav-link">Notifications</Link>
                <Link to="/profile" onClick={closeMenu} className="nav-link">My Profile</Link>
                <button type="button" onClick={handleLogout} className="nav-link text-left">Logout</button>
              </>
            ) : (
              <>
                <Link to="/login" onClick={closeMenu} className="nav-link">Login</Link>
                <Link to="/register" onClick={closeMenu} className="btn-primary">Get Started<ArrowUpRight size={16} /></Link>
              </>
            )}
          </div>
        </div>
      )}
    </nav>
  );
}
