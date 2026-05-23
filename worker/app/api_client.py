"""HMAC-signed callback into the Spring Boot API."""
from __future__ import annotations

import hashlib
import hmac
import json

import requests
from tenacity import retry, stop_after_attempt, wait_exponential

from .settings import Settings


def _sign(body: str, secret: str) -> str:
    return hmac.new(secret.encode("utf-8"), body.encode("utf-8"), hashlib.sha256).hexdigest()


@retry(stop=stop_after_attempt(3), wait=wait_exponential(min=0.5, max=4))
def patch_status(settings: Settings, appointment_id: int, status: str, note: str | None = None) -> None:
    payload = {"status": status}
    if note:
        payload["note"] = note
    body = json.dumps(payload, separators=(",", ":"))  # canonical for HMAC stability
    sig = _sign(body, settings.worker_hmac_secret)
    url = f"{settings.api_base_url}/internal/appointments/{appointment_id}/status"
    r = requests.patch(
        url,
        data=body,
        headers={"Content-Type": "application/json", "X-Worker-Signature": sig},
        timeout=5,
    )
    r.raise_for_status()
