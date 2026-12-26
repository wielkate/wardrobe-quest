import { useEffect, useState } from "react";
import { currentEmail, type DollState, dollState } from "./api";
import { AuthPage } from "./AuthPage";
import { DollPickerPage } from "./DollPickerPage";
import { WardrobePage } from "./WardrobePage";
import "./styles.css";

export function App() {
  // undefined: still checking. null: logged out.
  const [email, setEmail] = useState<string | null | undefined>(undefined);

  useEffect(() => {
    currentEmail().then(setEmail, () => setEmail(null));
  }, []);

  // undefined: still loading.
  const [doll, setDoll] = useState<DollState>();
  const [dollFailed, setDollFailed] = useState(false);
  const [changingDoll, setChangingDoll] = useState(false);

  useEffect(() => {
    if (!email) return;
    setDollFailed(false);
    dollState().then(setDoll, () => setDollFailed(true));
    // Forgets the doll on logout, so the next user never sees it.
    return () => {
      setDoll(undefined);
      setChangingDoll(false);
    };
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
  if (doll.model === null || changingDoll) {
    return (
      <DollPickerPage
        state={doll}
        onChosen={() => {
          setChangingDoll(false);
          dollState().then(setDoll, () => setDollFailed(true));
        }}
      />
    );
  }
  return (
    <WardrobePage
      email={email}
      doll={doll.model}
      onChangeDoll={() => setChangingDoll(true)}
      onLogout={() => setEmail(null)}
    />
  );
}
