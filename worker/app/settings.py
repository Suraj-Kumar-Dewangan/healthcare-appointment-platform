"""Runtime settings loaded from env vars. All have safe local-dev defaults."""
from __future__ import annotations

import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    rabbit_url: str
    api_base_url: str
    worker_hmac_secret: str
    exchange: str
    queue: str
    routing_key: str

    @staticmethod
    def from_env() -> "Settings":
        return Settings(
            rabbit_url=os.environ.get("RABBITMQ_URL", "amqp://guest:guest@localhost:5672/"),
            api_base_url=os.environ.get("API_BASE_URL", "http://localhost:8080"),
            worker_hmac_secret=os.environ.get("WORKER_HMAC_SECRET", "dev-only-worker-hmac-secret"),
            exchange=os.environ.get("RABBIT_EXCHANGE", "appointments.exchange"),
            queue=os.environ.get("RABBIT_QUEUE", "appointments.events.q"),
            routing_key=os.environ.get("RABBIT_ROUTING_KEY", "appointment.booked.v1"),
        )
