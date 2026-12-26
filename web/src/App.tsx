import { useEffect, useState } from "react";
import { currentDoll, currentEmail } from "./api";
import { AuthPage } from "./AuthPage";
import { DollPickerPage } from "./DollPickerPage";
import type { DollModel } from "./dolls";
import { WardrobePage } from "./WardrobePage";
import "./styles.css";

export function App() {
  // undefined: still checking. null: logged out.
  const [email, setEmail] = useState<string | null | undefined>(undefined);

  useEffect(() => {
    currentEmail().then(setEmail, () => setEmail(null));
  }, []);

  // undefined: still loading. null: quest 0 is not done.
  const [doll, setDoll] = useState<DollModel | null>();
  const [dollFailed, setDollFailed] = useState(false);

  useEffect(() => {
    if (!email) return;
    setDollFailed(false);
    currentDoll().then(setDoll, () => setDollFailed(true));
    // Forgets the doll on logout, so the next user never sees it.
    return () => setDoll(undefined);
  }, [email]);

  if (email === undefined) {
    return <h1 className="loading">Wardrobe Quest</h1>;
  }
  if (email === null) {
    return <AuthPage onLogin={setEmail} />;
  }
  if (dollFailed) {
    return <p role="alert" className="loading">Something went wrong. Reload the page.</p>;
  }
  if (doll === undefined) {
    return <h1 className="loading">Wardrobe Quest</h1>;
  }
  if (doll === null) {
    return <DollPickerPage onChosen={setDoll} />;
  }
  return <WardrobePage email={email} doll={doll} onLogout={() => setEmail(null)} />;
}
