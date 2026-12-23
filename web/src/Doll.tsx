type Props = { layers: string[]; caption?: string };

/** The base doll with clothing layers drawn over it. Every layer shares the doll's canvas size. */
export function Doll({ layers, caption }: Props) {
  return (
    <figure className="doll">
      <div className="doll-layers">
        <img src="/doll/base.png" alt={caption ? `Doll: ${caption}` : "Your doll"} />
        {layers.map((src) => (
          <img key={src} src={src} alt="" />
        ))}
      </div>
      {caption && <figcaption>{caption}</figcaption>}
    </figure>
  );
}
