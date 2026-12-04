import { ArrowRight, Eye, EyeOff, LockKeyhole, Mail } from "lucide-react";
import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../auth";
import { SiteHeader } from "../components/SiteHeader";

export function LoginPage() {
  const { login } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const registrationSuccessful =
    (location.state as { registrationSuccessful?: boolean } | null)
      ?.registrationSuccessful === true;
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setBusy(true);
    try {
      await login(email, password);
      navigate("/dashboard", { replace: true });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Unable to sign in");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="min-h-screen bg-canvas">
      <SiteHeader />
      <main className="mx-auto grid min-h-[calc(100vh-68px)] max-w-7xl items-center gap-8 px-5 py-6 md:grid-cols-[1fr_0.85fr] md:gap-10 md:px-8 md:py-8">
        <section className="max-w-xl">
          <div className="eyebrow"><span className="h-2 w-2 rounded-full bg-accent" /> A better-connected neighborhood</div>
          <h1 className="mt-5 text-4xl font-semibold leading-[1.1] tracking-tight text-navy sm:text-5xl">
            Good things happen <span className="text-primary">when we’re</span> connected.
          </h1>
          <p className="mt-5 max-w-lg text-base leading-7 text-slate-600">
            Your trusted place for local updates, upcoming events, helpful contacts and the everyday details that make a community feel like home.
          </p>
          <p className="mt-4 text-sm font-medium text-navy">Neighbors keeping neighbors in the know</p>
          <img
            src="/neighborhood-illustration.svg"
            alt=""
            className="mt-3 hidden w-full max-w-[500px] md:block"
          />
        </section>

        <section className="mx-auto w-full max-w-md rounded-xl border border-slate-200 bg-white p-6 shadow-soft sm:p-8">
          <div className="mb-6">
            <div className="mb-4 grid h-11 w-11 place-items-center rounded-lg bg-primary-soft text-primary">
              <LockKeyhole size={21} />
            </div>
            <h2 className="text-2xl font-semibold tracking-tight text-navy">Welcome back</h2>
            <p className="mt-2 text-sm leading-6 text-slate-500">Sign in to pick up where your community left off.</p>
          </div>
          <form onSubmit={submit} className="space-y-4">
            {registrationSuccessful && (
              <p role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-800">
                Registration successful. Please log in.
              </p>
            )}
            <label className="field-label">
              Email address
              <span className="input-icon"><Mail size={17} />
                <input className="input-control" type="email" autoComplete="email" required value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@example.com" />
              </span>
            </label>
            <label className="field-label">
              Password
              <span className="input-icon">
                <input className="input-control" type={showPassword ? "text" : "password"} autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} placeholder="Your password" />
                <button type="button" className="grid h-10 w-10 shrink-0 place-items-center rounded-md text-slate-500 hover:text-navy focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-600" onClick={() => setShowPassword((visible) => !visible)} aria-label={showPassword ? "Hide password" : "Show password"} aria-pressed={showPassword}>
                  {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                </button>
              </span>
            </label>
            {error && <p role="alert" className="form-error">{error}</p>}
            <button type="submit" className="button-primary mt-2 w-full !justify-center" disabled={busy}>
              {busy ? "Signing you in..." : "Sign in"} {!busy && <ArrowRight size={17} />}
            </button>
          </form>
          <p className="mt-6 text-center text-sm text-slate-500">
            New around here? <Link to="/register" className="font-semibold text-primary hover:underline">Create an account</Link>
          </p>
          <p className="mt-7 border-t border-slate-100 pt-5 text-center text-xs leading-5 text-slate-400">
            Your community account keeps your submissions and profile private.
          </p>
        </section>
      </main>
    </div>
  );
}
