// Where each star is, in percent of the stage.
const STARS = [
  [30, 30], [71, 33], [80, 17], [26, 52], [75, 56], [40, 66],
  [63, 75], [50, 42], [35, 19], [69, 20], [30, 84], [70, 87],
];

/** Stars over the doll that play once and then report that they are done. */
export function Sparkles({ onDone }: { onDone: () => void }) {
  return (
    <div
      className="sparkles"
      aria-hidden="true"
      // The stars' own animations end here too, so only the container's counts.
      onAnimationEnd={(event) => {
        if (event.target === event.currentTarget) onDone();
      }}
    >
      {STARS.map(([x, y], index) => (
        <svg key={index} viewBox="-11 -11 22 22" style={{ left: `${x}%`, top: `${y}%`, animationDelay: `${(index % 4) * 0.12}s` }}>
          <path d="M0 -10L3 -3 10 0 3 3 0 10 -3 3 -10 0 -3 -3Z" />
        </svg>
      ))}
    </div>
  );
}
