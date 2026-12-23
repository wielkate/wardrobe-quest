import { useEffect, useState } from "react";
import { type Box, opaqueBounds } from "./bounds";

type Picture = { width: number; height: number; box: Box };

/** An item is a layer of the doll's size and mostly empty, so the preview zooms in on the item. */
export function Thumbnail({ src, alt }: { src: string; alt: string }) {
  const [picture, setPicture] = useState<Picture>();

  useEffect(() => {
    const image = new Image();
    image.onload = () => setPicture(measure(image));
    image.src = src;
    return () => {
      image.onload = null;
    };
  }, [src]);

  if (!picture) {
    return <img src={src} alt={alt} />;
  }
  const { box, width, height } = picture;
  return (
    <svg role="img" aria-label={alt} viewBox={`${box.x} ${box.y} ${box.width} ${box.height}`}>
      <image href={src} width={width} height={height} />
    </svg>
  );
}

function measure(image: HTMLImageElement): Picture | undefined {
  const { naturalWidth: width, naturalHeight: height } = image;
  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;
  const context = canvas.getContext("2d");
  if (!context) return undefined;
  context.drawImage(image, 0, 0);
  const box = opaqueBounds(context.getImageData(0, 0, width, height).data, width, height);
  return box && { width, height, box };
}
