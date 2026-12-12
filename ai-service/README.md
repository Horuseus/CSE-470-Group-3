# Bunon AI similarity service (F2)

A small FastAPI service that turns a design picture into multi-view embeddings (full image plus overlapping crops)
and scores uploads against registered designs in Bunon, catching cropped, flipped, rotated, and slightly edited copies.
If the service is off, Bunon falls back to its built-in multi-crop picture check, so nothing breaks.

## Run

```bash
cd ai-service
python -m venv .venv
.venv\Scripts\activate          # Windows   (Mac/Linux: source .venv/bin/activate)
pip install -r requirements.txt
uvicorn main:app --port 8000
```

Open http://localhost:8000/health. It should answer `{"status":"ok","model":"classic-v2"}` (or `"resnet18-mv1"`).
The Designs page in Bunon shows whether the service was found.

For the pretrained ResNet-18 model (`resnet18-mv1`), also run `pip install torch torchvision` (the first start downloads the weights).
Without them the service uses the built-in multi-view embedding (`classic-v2`). Set `BUNON_EMBEDDER=classic` to force it.

## API

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/health` | `{status, model}` |
| POST | `/analyse` | multipart: `image` (file) and `candidates` (JSON list of `{id, model, embedding}`) |

`/analyse` answers `{model, embedding, scores: [{id, percent}]}`. Only candidates made by the same model are scored.
Bunon automatically backfills older designs from `uploads/` when the service is online.

## Settings in Bunon (`application.properties`)

- `bunon.similarity.enabled` (true/false)
- `bunon.similarity.url` (default `http://localhost:8000`)
- `bunon.similarity.threshold` (default 80): the score from which the AI flags a look-alike

## Tests

```bash
python -m pytest tests
```
