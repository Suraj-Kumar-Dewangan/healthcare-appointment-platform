"""Event payload schemas — must stay in sync with events/appointment.booked.v1.json."""
from __future__ import annotations

from pydantic import BaseModel, Field


class AppointmentBookedV1(BaseModel):
    appointment_id: int
    user_id: int
    user_email: str
    user_name: str
    doctor_id: int
    doctor_name: str
    slot_start: str
    status: str = Field(default="PENDING_NOTIFICATION")
