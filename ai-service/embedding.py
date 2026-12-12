import io
import logging
import os

import numpy as np
from PIL import Image, ImageOps, UnidentifiedImageError

log = logging.getLogger("bunon.ai")

CLASSIC_MODEL = "classic-v2"
RESNET_MODEL = "resnet18-mv1"
MAX_PIXELS = 50_000_000


def _dct_basis(n: int) -> np.ndarray:
    k = np.arange(n, dtype=np.float32)[:, None]
    i = np.arange(n, dtype=np.float32)[None, :]
    basis = np.cos(np.pi * (2 * i + 1) * k / (2 * n))
    basis[0] *= np.sqrt(1.0 / n)
    basis[1:] *= np.sqrt(2.0 / n)
    return basis


_DCT32 = _dct_basis(32)
_HANN64 = np.outer(np.hanning(64), np.hanning(64)).astype(np.float32)


def load_image(data: bytes) -> Image.Image:
    try:
        Image.MAX_IMAGE_PIXELS = MAX_PIXELS
        image = Image.open(io.BytesIO(data))
        image.load()
    except (UnidentifiedImageError, OSError, Image.DecompressionBombError) as exc:
        raise ValueError("The file is not a picture that can be read.") from exc
    if image.mode in ("RGBA", "LA", "P"):
        image = image.convert("RGBA")
        background = Image.new("RGBA", image.size, (255, 255, 255, 255))
        image = Image.alpha_composite(background, image)
    return image.convert("RGB")


def _unit(vector: np.ndarray) -> np.ndarray:
    norm = float(np.linalg.norm(vector))
    return (vector / norm).astype(np.float32) if norm > 1e-8 else np.zeros_like(vector, dtype=np.float32)


def _norm_gray(image: Image.Image, size: int) -> np.ndarray:
    gray = np.asarray(image.convert("L").resize((size, size), Image.BILINEAR), dtype=np.float32)
    mean = gray.mean()
    std = gray.std()
    return (gray - mean) / std if std > 1e-3 else (gray - mean)


def classic_embedding(image: Image.Image) -> np.ndarray:
    hsv = np.asarray(image.resize((64, 64), Image.BILINEAR).convert("HSV"), dtype=np.float32)
    h = hsv[..., 0] / 256.0 * 16.0
    s = hsv[..., 1] / 255.0
    v = hsv[..., 2] / 255.0

    h0 = np.floor(h).astype(np.int32) % 16
    h1 = (h0 + 1) % 16
    frac = h - np.floor(h)
    w_sat = s + 0.05
    hue_hist = np.bincount(h0.ravel(), weights=((1.0 - frac) * w_sat).ravel(), minlength=16).astype(np.float32)
    hue_hist += np.bincount(h1.ravel(), weights=(frac * w_sat).ravel(), minlength=16).astype(np.float32)
    hue_hist = _unit(hue_hist - hue_hist.mean())

    s_idx = np.minimum((s * 8.0).astype(np.int32), 7)
    sat_hist = np.bincount(s_idx.ravel(), minlength=8).astype(np.float32)
    sat_hist = _unit(sat_hist - sat_hist.mean())

    v_min, v_max = float(np.percentile(v, 5)), float(np.percentile(v, 95))
    v_norm = np.clip((v - v_min) / max(v_max - v_min, 0.15), 0.0, 0.999)
    val_hist = np.bincount((v_norm * 8.0).astype(np.int32).ravel(), minlength=8).astype(np.float32)
    val_hist = _unit(val_hist - val_hist.mean())

    colour = _unit(np.concatenate([hue_hist * 1.4, sat_hist * 0.8, val_hist * 0.6]))

    g64 = _norm_gray(image, 64)
    fft = np.abs(np.fft.fftshift(np.fft.fft2(g64 * _HANN64)))
    log_mag = np.log1p(fft)
    yy, xx = np.mgrid[-32:32, -32:32]
    rr = np.hypot(xx, yy)
    ang = np.mod(np.arctan2(yy, xx), np.pi)
    mask = (rr >= 2.0) & (rr < 30.0)
    r_bin = np.minimum(((rr[mask] - 2.0) / 28.0 * 6.0).astype(np.int32), 5)
    a_bin = np.minimum((ang[mask] / np.pi * 8.0).astype(np.int32), 7)
    polar_idx = r_bin * 8 + a_bin
    fft_feat = np.bincount(polar_idx, weights=log_mag[mask], minlength=48).astype(np.float32)
    fft_counts = np.maximum(np.bincount(polar_idx, minlength=48).astype(np.float32), 1.0)
    fft_feat = fft_feat / fft_counts
    fft_feat = _unit(fft_feat - fft_feat.mean())

    gy, gx = np.gradient(g64)
    mag = np.hypot(gx, gy)
    ang_g = np.mod(np.arctan2(gy, gx), np.pi)
    b12 = np.minimum((ang_g / np.pi * 12.0).astype(np.int32), 11)
    ghog = np.bincount(b12.ravel(), weights=mag.ravel(), minlength=12).astype(np.float32)
    global_hog = _unit(ghog - ghog.mean())

    b8 = np.minimum((ang_g / np.pi * 8.0).astype(np.int32), 7)
    cells = []
    for cy in (0, 32):
        for cx in (0, 32):
            cb = b8[cy:cy + 32, cx:cx + 32].ravel()
            cm = mag[cy:cy + 32, cx:cx + 32].ravel()
            h8 = np.bincount(cb, weights=cm, minlength=8).astype(np.float32)
            cells.append(h8 - h8.mean())
    spatial_hog = _unit(np.concatenate(cells))
    edges = _unit(np.concatenate([global_hog * 0.9, spatial_hog * 1.1]))

    g32 = _norm_gray(image, 32)
    dct = _DCT32 @ g32 @ _DCT32.T
    structure = _unit(dct[:8, :8].ravel()[1:])

    combined = np.concatenate([
        structure * 0.9,
        fft_feat * 1.1,
        edges * 1.0,
        colour * 1.0,
    ]).astype(np.float32)
    return _unit(combined)


def canonical_crops(image: Image.Image) -> list[Image.Image]:
    w, h = image.size

    def box(x0: float, y0: float, x1: float, y1: float) -> Image.Image:
        left = min(w - 1, max(0, int(w * x0)))
        top = min(h - 1, max(0, int(h * y0)))
        right = max(left + 1, min(w, int(w * x1)))
        bottom = max(top + 1, min(h, int(h * y1)))
        return image.crop((left, top, right, bottom))

    return [
        image,
        box(0.10, 0.10, 0.90, 0.90),
        box(0.175, 0.175, 0.825, 0.825),
        box(0.00, 0.00, 0.75, 0.75),
        box(0.25, 0.00, 1.00, 0.75),
        box(0.00, 0.25, 0.75, 1.00),
        box(0.25, 0.25, 1.00, 1.00),
    ]


def query_augmentations(image: Image.Image) -> list[Image.Image]:
    return [
        ImageOps.mirror(image),
        ImageOps.flip(image),
        image.rotate(90, expand=True),
        image.rotate(180, expand=True),
        image.rotate(270, expand=True),
    ]


def _normalize_rows(matrix: np.ndarray) -> np.ndarray:
    norms = np.linalg.norm(matrix, axis=1, keepdims=True)
    norms = np.where(norms > 1e-8, norms, 1.0)
    return (matrix / norms).astype(np.float32)


class Embedder:
    def __init__(self, mode: str | None = None):
        self.mode = (mode or os.getenv("BUNON_EMBEDDER", "auto")).lower()
        self.name = CLASSIC_MODEL
        self._net = None
        self._transform = None
        self._torch = None
        if self.mode in ("auto", "resnet"):
            self._try_load_resnet()

    def _try_load_resnet(self) -> None:
        try:
            import torch
            from torchvision import models

            weights = models.ResNet18_Weights.DEFAULT
            net = models.resnet18(weights=weights)
            net.fc = torch.nn.Identity()
            net.eval()
            self._torch, self._net, self._transform = torch, net, weights.transforms()
            self.name = RESNET_MODEL
        except Exception as exc:
            log.warning("ResNet-18 is not available (%s). Using the built-in embedding instead.", exc)
            if self.mode == "resnet":
                raise

    def _embed_batch(self, images: list[Image.Image]) -> np.ndarray:
        if self._net is None:
            return _normalize_rows(np.stack([classic_embedding(img) for img in images], axis=0))
        with self._torch.no_grad():
            batch = self._torch.stack([self._transform(img) for img in images], dim=0)
            vectors = self._net(batch).numpy().astype(np.float32)
            return _normalize_rows(vectors)

    def embed(self, image: Image.Image) -> tuple[str, np.ndarray]:
        return self.name, self._embed_batch([image])[0]

    def embed_query(self, image: Image.Image) -> tuple[str, np.ndarray, np.ndarray]:
        canon_imgs = canonical_crops(image)
        aug_imgs = query_augmentations(image)
        all_vecs = self._embed_batch(canon_imgs + aug_imgs)
        n = len(canon_imgs)
        return self.name, all_vecs[:n], all_vecs[n:]


def similarity_percent(a: np.ndarray, b: np.ndarray) -> float:
    if a.shape != b.shape:
        return 0.0
    denominator = float(np.linalg.norm(a) * np.linalg.norm(b))
    if denominator == 0:
        return 0.0
    cosine = float(np.dot(a, b)) / denominator
    return round(max(0.0, min(1.0, cosine)) * 100, 2)


def multiview_similarity_percent(q_canon: np.ndarray, q_aug: np.ndarray, candidate: np.ndarray) -> float:
    if candidate.ndim == 1:
        candidate = candidate[None, :]
    if candidate.ndim != 2 or candidate.shape[0] == 0 or candidate.shape[1] != q_canon.shape[1]:
        return 0.0
    cand = _normalize_rows(candidate)
    q_global = np.vstack([q_canon[0:1], q_aug])
    s1 = float(np.max(q_global @ cand.T))
    s2 = float(np.max(q_canon @ cand[0:1].T))
    best = max(s1, s2)
    if q_canon.shape[0] > 1 and cand.shape[0] > 1:
        best = max(best, float(np.dot(q_canon[1], cand[1])))
    return round(max(0.0, min(1.0, best)) * 100.0, 2)
