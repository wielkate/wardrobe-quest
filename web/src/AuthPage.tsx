import { type FormEvent, useState } from "react";
import { ApiError, currentEmail, logIn, register } from "./api";
import { Doll } from "./Doll";

function message(error: unknown, registering: boolean): string {
  const status = error instanceof ApiError ? error.status : 0;
  if (status === 401) return "Wrong email or password.";
  if (status === 409) return "This email already has an account.";
  if (status === 400 && registering) return "Use a valid email and at least 12 characters.";
  return "Something went wrong. Try again.";
}

export function AuthPage({ onLogin }: { onLogin: (email: string) => void }) {
  const [registering, setRegistering] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      if (registering) await register(email, password);
      await logIn(email, password);
      onLogin(await currentEmail());
    } catch (failure) {
      setError(message(failure, registering));
      setBusy(false);
    }
  }

  return (
    <main className="auth">
      <div className="stage">
        <Doll layers={["/doll/sample-outfit.svg"]} caption="Sample outfit" />
      </div>
      <form className="panel" onSubmit={submit}>
        <h1>Wardrobe Quest</h1>
        <h2>{registering ? "Create your account" : "Welcome back"}</h2>
        <label>
          Email
          <input type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />
        </label>
        <label>
          Password
          <input
            type="password"
            required
            minLength={registering ? 12 : undefined}
            autoComplete={registering ? "new-password" : "current-password"}
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </label>
        {error && <p role="alert">{error}</p>}
        <button className="primary" disabled={busy}>
          {registering ? "Register" : "Log in"}
        </button>
        <button type="button" onClick={() => { setRegistering(!registering); setError(""); }}>
          {registering ? "I have an account" : "Create an account"}
        </button>
      </form>
    </main>
  );
}
