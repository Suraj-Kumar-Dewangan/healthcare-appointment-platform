"""Notification sender. Mocked for the assignment — logs to stdout with structured format.

In production, swap `send` for SES/SendGrid/Twilio. The interface stays the same.
"""
from __future__ import annotations

import json
import logging

from .schemas import AppointmentBookedV1

log = logging.getLogger(__name__)


def send(event: AppointmentBookedV1) -> None:
    log.info("notification.sent %s", json.dumps({
        "to": event.user_email,
        "subject": f"Appointment confirmed with {event.doctor_name}",
        "slot_start": event.slot_start,
        "appointment_id": event.appointment_id,
    }))
