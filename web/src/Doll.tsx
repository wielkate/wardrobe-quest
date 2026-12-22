/** The base doll with clothing layers drawn over it. Every layer shares the doll's canvas size. */
export function Doll() {
  return (
    <figure className="doll">
      <div className="doll-layers">
        <img src="/doll/base.png" alt="Doll wearing a sample outfit" />
        <img src="/doll/sample-outfit.svg" alt="" />
      </div>
      <figcaption>Sample outfit</figcaption>
    </figure>
  );
}
