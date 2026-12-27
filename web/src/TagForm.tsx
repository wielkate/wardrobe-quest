import { COLORS, FORMALITY, SEASONS, tagLabel, type Tags, toggleValue, WEATHER } from "./tags";

type Props = { tags: Tags; onChange: (tags: Tags) => void };

const TEXT_FIELDS = [
  { name: "type", label: "Type" },
  { name: "material", label: "Material" },
  { name: "pattern", label: "Pattern" },
  { name: "style", label: "Style" },
] as const;

export function TagForm({ tags, onChange }: Props) {
  return (
    <div className="tag-form">
      {TEXT_FIELDS.map(({ name, label }) => (
        <label key={name}>
          {label}
          <input value={tags[name]} maxLength={60} onChange={(event) => onChange({ ...tags, [name]: event.target.value })} />
        </label>
      ))}
      <Chips
        // The chips keep their places, so the label says which color is first.
        label={tags.colors.length > 0 ? `Colors (main: ${tagLabel(tags.colors[0])})` : "Colors"}
        options={COLORS}
        chosen={tags.colors}
        onChoose={(value) => onChange({ ...tags, colors: toggleValue(tags.colors, value) })}
      />
      <Chips
        label="Season"
        options={SEASONS}
        chosen={tags.seasons}
        onChoose={(value) => onChange({ ...tags, seasons: toggleValue(tags.seasons, value) })}
      />
      <Chips
        label="Weather"
        options={WEATHER}
        chosen={tags.weather}
        onChoose={(value) => onChange({ ...tags, weather: toggleValue(tags.weather, value) })}
      />
      <Chips
        label="Formality"
        options={FORMALITY}
        chosen={[tags.formality]}
        onChoose={(formality) => onChange({ ...tags, formality })}
      />
      <label className="wide">
        Description
        <textarea
          rows={2}
          maxLength={500}
          value={tags.description}
          onChange={(event) => onChange({ ...tags, description: event.target.value })}
        />
      </label>
    </div>
  );
}

type ChipsProps = { label: string; options: string[]; chosen: string[]; onChoose: (value: string) => void };

function Chips({ label, options, chosen, onChoose }: ChipsProps) {
  return (
    <fieldset className="wide">
      <legend>{label}</legend>
      {options.map((option) => (
        <button key={option} type="button" aria-pressed={chosen.includes(option)} onClick={() => onChoose(option)}>
          {tagLabel(option)}
        </button>
      ))}
    </fieldset>
  );
}
