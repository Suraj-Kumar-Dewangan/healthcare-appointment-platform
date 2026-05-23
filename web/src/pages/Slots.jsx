import React, { useEffect, useMemo, useState } from 'react';
import { api } from '../api/client.js';
import Toast from '../components/Toast.jsx';
import Tilt3D from '../components/Tilt3D.jsx';

function fmt(iso) {
  return new Date(iso).toLocaleString(undefined, {
    weekday: 'short', month: 'short', day: 'numeric',
    hour: 'numeric', minute: '2-digit',
  });
}

function specialtyIcon(s) {
  const k = (s || '').toLowerCase();
  if (k.includes('cardio')) return '❤️';
  if (k.includes('pedi'))   return '🧸';
  if (k.includes('derm'))   return '🌿';
  if (k.includes('general'))return '🩺';
  return '👨‍⚕️';
}

export default function Slots() {
  const [slots, setSlots] = useState([]);
  const [busyId, setBusyId] = useState(null);
  const [toast, setToast] = useState({ message: '', kind: 'info' });

  async function load() {
    setToast({ message: 'Fetching available slots...', kind: 'info' });
    try {
      const s = await api.slots();
      setSlots(s);
      setToast({ message: '', kind: 'info' });
    } catch (e) {
      setToast({ message: e.message, kind: 'error' });
    }
  }

  useEffect(() => { load(); }, []);

  async function book(slot) {
    setBusyId(slot.id);
    setToast({ message: 'Booking appointment...', kind: 'info' });
    try {
      const appt = await api.book({ slotId: slot.id });
      setToast({ message: 'Appointment booked! Head to My appointments to pay.', kind: 'info' });
      pollUntilConfirmed(appt.id);
    } catch (e) {
      setToast({ message: e.message, kind: 'error' });
    } finally {
      setBusyId(null);
    }
  }

  async function pollUntilConfirmed(id) {
    for (let i = 0; i < 15; i++) {
      await new Promise(r => setTimeout(r, 1000));
      try {
        const a = await api.get(id);
        if (a.status === 'CONFIRMED') {
          setToast({ message: `✅ Confirmed with ${a.doctorName} on ${fmt(a.slotStart)}. You can now pay.`, kind: 'info' });
          load();
          return;
        }
        if (a.status === 'FAILED') {
          setToast({ message: 'Notification failed — appointment marked FAILED.', kind: 'error' });
          return;
        }
      } catch {}
    }
    setToast({ message: 'Still processing — check your appointments.', kind: 'info' });
  }

  const stats = useMemo(() => {
    const doctorSet = new Set(slots.map(s => s.doctorId));
    return { doctors: doctorSet.size, slots: slots.length };
  }, [slots]);

  return (
    <div className="app">
      <div className="hero">
        <span className="hero-eyebrow">🩺 Book in seconds</span>
        <h1>Care that fits your schedule.</h1>
        <p>
          Browse open slots with our top-rated specialists. Book a time, pay
          securely, and cancel any time for a full automatic refund.
        </p>
        <div className="hero-stats">
          <div className="hero-stat">
            <div className="n">{stats.doctors || '—'}</div>
            <div className="l">Doctors available</div>
          </div>
          <div className="hero-stat">
            <div className="n">{stats.slots || '—'}</div>
            <div className="l">Open slots this week</div>
          </div>
          <div className="hero-stat">
            <div className="n">100%</div>
            <div className="l">Auto refund on cancel</div>
          </div>
        </div>
      </div>

      <div className="section-title">
        Available appointments
        <span style={{ flex: 1 }} />
        <button className="ghost" onClick={load} style={{ padding: '6px 14px', fontSize: 12 }}>↻ Refresh</button>
      </div>

      {slots.length === 0 && (
        <div className="card"><p className="muted">No slots in the next two weeks. Check back soon.</p></div>
      )}

      {slots.map(s => (
        <Tilt3D key={s.id}>
          <div className="row">
            <div className="doc-avatar">{specialtyIcon(s.specialty)}</div>
            <div style={{ flex: 1, minWidth: 220 }}>
              <div className="doc-name">{s.doctorName}</div>
              <div className="doc-spec">{s.specialty}</div>
              <div className="slot-time">
                <span className="dot" /> {fmt(s.slotStart)}
              </div>
            </div>
            <div className="fee-badge">
              <span className="ccy">{s.currency}</span>
              <span className="amt">{Number(s.consultationFee).toFixed(0)}</span>
              <span className="per">/ visit</span>
            </div>
            <button onClick={() => book(s)} disabled={busyId === s.id}>
              {busyId === s.id ? 'Booking…' : 'Book this slot →'}
            </button>
          </div>
        </Tilt3D>
      ))}

      <Toast message={toast.message} kind={toast.kind} />
    </div>
  );
}
