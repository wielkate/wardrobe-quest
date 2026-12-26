type Props = { layers: string[]; base?: string; caption?: string };

/** The base doll with clothing layers drawn over it. Every layer shares the doll's canvas size. */
export function Doll({ layers, base = "/doll/base.png", caption }: Props) {
  return (
    <figure className="doll">
      <div className="doll-layers">
        <img src={base} alt={caption ? `Doll: ${caption}` : "Your doll"} />
        {layers.map((src) => (
          <img key={src} src={src} alt="" />
        ))}
      </div>
      {caption && <figcaption>{caption}</figcaption>}
    </figure>
  );
}
