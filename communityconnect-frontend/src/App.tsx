import { Navigate, Route, Routes } from "react-router-dom";
import { useAuth } from "./auth";
import { ProtectedRoute } from "./components/ProtectedRoute";
import { AdminPage } from "./pages/AdminPage";
import { DashboardPage } from "./pages/DashboardPage";
import { LoginPage } from "./pages/LoginPage";
import { RegisterPage } from "./pages/RegisterPage";

function LandingRedirect() {
  const { user, loading } = useAuth();
  if (loading) {
    return <div className="grid min-h-screen place-items-center bg-canvas text-sm font-medium text-slate-500" role="status"><span className="flex items-center gap-3"><span className="h-4 w-4 animate-spin rounded-full border-2 border-blue-200 border-t-blue-600" />Loading your community...</span></div>;
  }
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={user.role === "ADMIN" ? "/admin" : "/dashboard"} replace />;
}

export function App() {
  return (
    <Routes>
      <Route path="/" element={<LandingRedirect />} />
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />
      <Route path="/dashboard" element={<ProtectedRoute role="RESIDENT"><DashboardPage /></ProtectedRoute>} />
      <Route path="/admin" element={<ProtectedRoute role="ADMIN"><AdminPage /></ProtectedRoute>} />
      <Route path="*" element={<LandingRedirect />} />
    </Routes>
  );
}
