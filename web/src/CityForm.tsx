import { type FormEvent, useState } from "react";

type Props = { saving: boolean; onSave: (city: string) => void; onCancel?: () => void };

export function CityForm({ saving, onSave, onCancel }: Props) {
  const [city, setCity] = useState("");

  function submit(event: FormEvent) {
    event.preventDefault();
    if (city.trim()) onSave(city.trim());
  }

  return (
    <form className="city-form" onSubmit={submit}>
      <label>
        Your city
        <input value={city} maxLength={100} required onChange={(event) => setCity(event.target.value)} />
      </label>
      <button className="primary" disabled={saving}>
        Save
      </button>
      {onCancel && (
        <button type="button" onClick={onCancel}>
          Cancel
        </button>
      )}
    </form>
  );
}
