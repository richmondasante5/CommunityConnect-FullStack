import { Navigate } from "react-router-dom";
import type { ReactNode } from "react";
import { useAuth } from "../auth";
import type { UserRole } from "../types";

export function ProtectedRoute({
  children,
  role,
}: {
  children: ReactNode;
  role?: UserRole;
}) {
  const { user, loading } = useAuth();
  if (loading) {
    return (
      <div className="grid min-h-screen place-items-center bg-canvas text-sm font-medium text-slate-500" role="status">
        <span className="flex items-center gap-3"><span className="h-4 w-4 animate-spin rounded-full border-2 border-blue-200 border-t-blue-600" />Loading your community...</span>
      </div>
    );
  }
  if (!user) return <Navigate to="/login" replace />;
  if (role && user.role !== role) {
    return <Navigate to={user.role === "ADMIN" ? "/admin" : "/dashboard"} replace />;
  }
  return children;
}
