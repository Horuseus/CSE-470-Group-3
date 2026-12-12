from fastapi import FastAPI, File, Form, HTTPException, UploadFile

from embedding import Embedder
from service import analyse as run_analysis

MAX_BYTES = 10 * 1024 * 1024

app = FastAPI(title="Bunon AI similarity service")
embedder = Embedder()


@app.get("/health")
def health():
    return {"status": "ok", "model": embedder.name}


@app.post("/analyse")
async def analyse(image: UploadFile = File(...), candidates: str = Form("[]")):
    data = await image.read()
    if not data or len(data) > MAX_BYTES:
        raise HTTPException(status_code=400, detail="Send a picture of up to 10 MB.")
    try:
        return run_analysis(data, candidates, embedder)
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc))
