# Evals

Model evaluations (accuracy, cost, speed) that run separately from CI. They start in Phase 2.
Do not commit personal photos here: this repository is public.

## Dataset

[ryanbadai/clothes-dataset](https://www.kaggle.com/datasets/ryanbadai/clothes-dataset), images from Carousell.

```sh
pip install -r evals/requirements.txt
python evals/download_dataset.py
```

It saves 50 images to `evals/data/`, grouped by folder name. Check the folder names against the real
dataset, and label main colors by hand.
