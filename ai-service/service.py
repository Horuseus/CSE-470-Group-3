import json

import numpy as np

from embedding import Embedder, load_image, multiview_similarity_percent

MAX_CANDIDATES = 5000


def parse_candidates(text: str) -> list[dict]:
    try:
        raw = json.loads(text or "[]")
    except json.JSONDecodeError as exc:
        raise ValueError("candidates must be a JSON list.") from exc
    if not isinstance(raw, list) or len(raw) > MAX_CANDIDATES:
        raise ValueError("candidates must be a JSON list of at most %d items." % MAX_CANDIDATES)
    return raw


def analyse(data: bytes, candidates_text: str, embedder: Embedder) -> dict:
    candidates = parse_candidates(candidates_text)
    image = load_image(data)
    model, q_canon, q_aug = embedder.embed_query(image)

    scores = []
    for item in candidates:
        try:
            if item["model"] != model:
                continue
            other = np.asarray(item["embedding"], dtype=np.float32)
            scores.append({
                "id": int(item["id"]),
                "percent": multiview_similarity_percent(q_canon, q_aug, other),
            })
        except (KeyError, TypeError, ValueError):
            continue

    return {
        "model": model,
        "embedding": [[round(float(v), 4) for v in row] for row in q_canon],
        "scores": scores,
    }
