import { ArrowRight, Eye, EyeOff, UserRoundPlus } from "lucide-react";
import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../auth";
import { SiteHeader } from "../components/SiteHeader";

export function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");
  const [email, setEmail] = useState("");
  const [phoneNumber, setPhoneNumber] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setBusy(true);
    try {
      await register(firstName, lastName, email, phoneNumber, password);
      navigate("/login", {
        replace: true,
        state: { registrationSuccessful: true },
      });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Unable to create account");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="min-h-screen bg-canvas">
      <SiteHeader />
      <main className="mx-auto flex min-h-[calc(100vh-68px)] max-w-7xl items-center justify-center px-5 py-6 md:py-8">
        <section className="w-full max-w-xl rounded-xl border border-slate-200 bg-white p-6 shadow-soft sm:p-8">
          <div className="mb-5">
            <div className="mb-4 grid h-11 w-11 place-items-center rounded-lg bg-primary-soft text-primary">
              <UserRoundPlus size={21} />
            </div>
            <p className="eyebrow">Make yourself at home</p>
            <h1 className="mt-3 text-2xl font-semibold tracking-tight text-navy sm:text-3xl">Join your community</h1>
            <p className="mt-2 text-sm leading-6 text-slate-500">Create a resident account to see what’s happening and share helpful updates.</p>
          </div>
          <form onSubmit={submit} className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <label className="field-label">First name
                <input className="input-control mt-2" autoComplete="given-name" maxLength={100} required value={firstName} onChange={(event) => setFirstName(event.target.value)} />
              </label>
              <label className="field-label">Last name
                <input className="input-control mt-2" autoComplete="family-name" maxLength={100} required value={lastName} onChange={(event) => setLastName(event.target.value)} />
              </label>
            </div>
            <label className="field-label">Email address
              <input className="input-control mt-2" type="email" autoComplete="email" maxLength={255} required value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@example.com" />
            </label>
            <label className="field-label">Phone number <span className="font-normal text-slate-400">(optional)</span>
              <input className="input-control mt-2" type="tel" autoComplete="tel" maxLength={20} value={phoneNumber} onChange={(event) => setPhoneNumber(event.target.value)} placeholder="(555) 123-4567" />
            </label>
            <label className="field-label">Password
              <span className="input-icon">
                <input className="input-control" type={showPassword ? "text" : "password"} autoComplete="new-password" minLength={8} maxLength={72} required value={password} onChange={(event) => setPassword(event.target.value)} placeholder="At least 8 characters" />
                <button type="button" className="grid h-10 w-10 shrink-0 place-items-center rounded-md text-slate-500 hover:text-navy focus:outline-none focus-visible:ring-2 focus-visible:ring-blue-600" onClick={() => setShowPassword((visible) => !visible)} aria-label={showPassword ? "Hide password" : "Show password"} aria-pressed={showPassword}>
                  {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                </button>
              </span>
            </label>
            {error && <p role="alert" className="form-error">{error}</p>}
            <button type="submit" className="button-primary mt-2 w-full !justify-center" disabled={busy}>
              {busy ? "Creating your account..." : "Create account"} {!busy && <ArrowRight size={17} />}
            </button>
          </form>
          <p className="mt-6 text-center text-sm text-slate-500">
            Already a neighbor? <Link to="/login" className="font-semibold text-primary hover:underline">Sign in</Link>
          </p>
        </section>
      </main>
    </div>
  );
}
