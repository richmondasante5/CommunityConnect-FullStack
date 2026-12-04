import { ArrowUpRight, LogOut, ShieldCheck } from "lucide-react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../auth";

export function SiteHeader() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  function signOut() {
    logout();
    navigate("/login");
  }

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200 bg-white">
      <div className="mx-auto flex h-[68px] max-w-7xl items-center justify-between px-5 sm:px-8">
        <Link to={user?.role === "ADMIN" ? "/admin" : "/dashboard"} className="flex items-center gap-3">
          <img src="/communityconnect-mark.svg" alt="" className="h-10 w-10" />
          <span>
            <span className="block text-[15px] font-bold tracking-tight text-navy">CommunityConnect</span>
            <span className="block text-[10px] font-semibold uppercase tracking-[0.17em] text-slate-400">Your neighborhood, together</span>
          </span>
        </Link>
        <nav className="flex items-center gap-3">
          {user ? (
            <>
              <span className="hidden text-sm font-medium text-slate-600 sm:inline">
                {user.firstName} {user.lastName}
              </span>
              {user.role === "ADMIN" && (
                <span className="hidden items-center gap-1 rounded-md bg-amber-50 px-3 py-1.5 text-xs font-semibold text-amber-800 md:inline-flex">
                  <ShieldCheck size={14} /> Admin
                </span>
              )}
              <button onClick={signOut} className="button-quiet" aria-label="Sign out">
                <LogOut size={16} /><span className="hidden sm:inline">Sign out</span>
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="button-quiet">Sign in</Link>
              <Link to="/register" className="button-primary !py-2.5">
                Join your community <ArrowUpRight size={15} />
              </Link>
            </>
          )}
        </nav>
      </div>
    </header>
  );
}
