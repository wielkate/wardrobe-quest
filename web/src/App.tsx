import { useEffect, useState } from "react";
import { currentEmail } from "./api";
import { AuthPage } from "./AuthPage";
import { WardrobePage } from "./WardrobePage";
import "./styles.css";

export function App() {
  // undefined: still checking. null: logged out.
  const [email, setEmail] = useState<string | null | undefined>(undefined);

  useEffect(() => {
    currentEmail().then(setEmail, () => setEmail(null));
  }, []);

  if (email === undefined) {
    return <h1 className="loading">Wardrobe Quest</h1>;
  }
  if (email === null) {
    return <AuthPage onLogin={setEmail} />;
  }
  return <WardrobePage email={email} onLogout={() => setEmail(null)} />;
}
