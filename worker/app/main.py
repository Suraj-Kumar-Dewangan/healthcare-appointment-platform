"""RabbitMQ consumer entrypoint.

Topology (declared by the Spring Boot side too — idempotent declarations here for safety):
- exchange:  topic, "appointments.exchange"
- queue:     "appointments.events.q" with DLX → "appointments.dlx" → "appointments.events.dlq"
- routing:   "appointment.booked.v1"

On failure we `basic_nack(requeue=False)` so the broker routes the message to the DLQ
rather than spinning in a redelivery loop.
"""
from __future__ import annotations

import json
import logging
import sys
import time

import pika
from pika.exceptions import AMQPConnectionError
from pydantic import ValidationError

from .api_client import patch_status
from .notifier import send
from .schemas import AppointmentBookedV1
from .settings import Settings

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s %(levelname)s %(name)s - %(message)s",
)
log = logging.getLogger("worker")


def make_handler(settings: Settings):
    def handle(ch, method, _props, body: bytes):
        try:
            event = AppointmentBookedV1.model_validate_json(body)
            log.info("event.received id=%s user=%s", event.appointment_id, event.user_email)

            send(event)
            patch_status(settings, event.appointment_id, "CONFIRMED", note="Notification delivered")

            ch.basic_ack(delivery_tag=method.delivery_tag)
            log.info("event.processed id=%s", event.appointment_id)
        except ValidationError as exc:
            log.error("event.invalid %s", exc.errors())
            ch.basic_nack(delivery_tag=method.delivery_tag, requeue=False)
        except Exception as exc:
            log.exception("event.failed err=%s", exc)
            # Best-effort: try to mark FAILED so the user sees status; ignore if API itself is down
            try:
                payload = json.loads(body)
                patch_status(settings, payload["appointment_id"], "FAILED", note=f"Worker error: {exc}")
            except Exception:
                pass
            ch.basic_nack(delivery_tag=method.delivery_tag, requeue=False)

    return handle


def connect(settings: Settings) -> pika.BlockingConnection:
    for attempt in range(1, 31):
        try:
            return pika.BlockingConnection(pika.URLParameters(settings.rabbit_url))
        except AMQPConnectionError as exc:
            log.warning("rabbit.connect.retry attempt=%s err=%s", attempt, exc)
            time.sleep(2)
    raise SystemExit("Could not connect to RabbitMQ")


def declare_topology(channel, settings: Settings) -> None:
    channel.exchange_declare(exchange=settings.exchange, exchange_type="topic", durable=True)
    channel.exchange_declare(exchange="appointments.dlx", exchange_type="topic", durable=True)
    channel.queue_declare(
        queue=settings.queue,
        durable=True,
        arguments={
            "x-dead-letter-exchange": "appointments.dlx",
            "x-dead-letter-routing-key": settings.routing_key,
        },
    )
    channel.queue_declare(queue="appointments.events.dlq", durable=True)
    channel.queue_bind(queue=settings.queue, exchange=settings.exchange, routing_key=settings.routing_key)
    channel.queue_bind(queue="appointments.events.dlq", exchange="appointments.dlx", routing_key=settings.routing_key)


def main() -> int:
    settings = Settings.from_env()
    log.info("worker.starting rabbit=%s api=%s", settings.rabbit_url, settings.api_base_url)

    conn = connect(settings)
    channel = conn.channel()
    declare_topology(channel, settings)
    channel.basic_qos(prefetch_count=10)
    channel.basic_consume(queue=settings.queue, on_message_callback=make_handler(settings))

    try:
        channel.start_consuming()
    except KeyboardInterrupt:
        channel.stop_consuming()
    finally:
        conn.close()
    return 0


if __name__ == "__main__":
    sys.exit(main())
