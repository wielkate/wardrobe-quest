"""Download the Kaggle clothes dataset and copy a small, balanced sample to evals/data/.

Usage: pip install -r evals/requirements.txt && python evals/download_dataset.py
The images have no stated license, so evals/data/ is git-ignored.
"""

import random
import shutil
from pathlib import Path

DATASET = "ryanbadai/clothes-dataset"
SAMPLE_SIZE = 50
TARGET = Path(__file__).parent / "data"
IMAGE_SUFFIXES = {".jpg", ".jpeg", ".png", ".webp"}


def images_by_label(root: Path) -> dict[str, list[Path]]:
    """Group images by the name of their folder."""
    groups: dict[str, list[Path]] = {}
    for path in sorted(root.rglob("*")):
        if path.suffix.lower() in IMAGE_SUFFIXES:
            groups.setdefault(path.parent.name, []).append(path)
    return groups


def balanced_sample(groups: dict[str, list[Path]], size: int) -> list[tuple[str, Path]]:
    """Take one image per label in turn, so every label is represented."""
    rng = random.Random(42)
    pools = {label: rng.sample(paths, len(paths)) for label, paths in groups.items()}
    picked: list[tuple[str, Path]] = []
    while len(picked) < size and any(pools.values()):
        for label, pool in pools.items():
            if pool and len(picked) < size:
                picked.append((label, pool.pop()))
    return picked


def copy_sample(sample: list[tuple[str, Path]], target: Path) -> None:
    for label, path in sample:
        folder = target / label
        folder.mkdir(parents=True, exist_ok=True)
        shutil.copy2(path, folder / path.name)


def main() -> None:
    import kagglehub

    root = Path(kagglehub.dataset_download(DATASET))
    sample = balanced_sample(images_by_label(root), SAMPLE_SIZE)
    if not sample:
        raise SystemExit(f"No images found in {root}")
    shutil.rmtree(TARGET, ignore_errors=True)
    copy_sample(sample, TARGET)
    print(f"Copied {len(sample)} images to {TARGET}")


if __name__ == "__main__":
    main()
