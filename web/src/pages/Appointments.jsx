import React, { useEffect, useState } from 'react';
import { api } from '../api/client.js';
import Toast from '../components/Toast.jsx';
import Tilt3D from '../components/Tilt3D.jsx';
import PaymentModal from '../components/PaymentModal.jsx';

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
  return '🩺';
}

export default function Appointments() {
  const [items, setItems] = useState([]);
  const [payments, setPayments] = useState({});  // appointmentId -> latest payment
  const [historyFor, setHistoryFor] = useState(null);
  const [history, setHistory] = useState([]);
  const [toast, setToast] = useState({ message: '', kind: 'info' });
  const [payFor, setPayFor] = useState(null);

  async function load() {
    try {
      const [r, allPayments] = await Promise.all([
        api.list(),
        api.payments().catch(() => []),
      ]);
      setItems(r);
      const byAppt = {};
      for (const p of allPayments) {
        if (!byAppt[p.appointmentId]) byAppt[p.appointmentId] = p;
      }
      setPayments(byAppt);
    } catch (e) {
      setToast({ message: e.message, kind: 'error' });
    }
  }

  useEffect(() => {
    load();
    const t = setInterval(load, 3000);
    return () => clearInterval(t);
  }, []);

  async function cancel(id) {
    if (!confirm('Cancel this appointment? Any payment will be refunded automatically.')) return;
    setToast({ message: 'Cancelling…', kind: 'info' });
    try {
      await api.cancel(id);
      // Refetch the (now-updated) payment so we can show the actual refund per policy.
      const updated = await api.payment(id).catch(() => null);
      let msg = 'Cancelled.';
      if (updated && updated.status === 'REFUNDED') {
        const refunded = Number(updated.refundAmount || 0);
        msg = refunded > 0
          ? `Cancelled. Refund of ${updated.currency} ${refunded.toFixed(2)} processed.`
          : `Cancelled. No refund (within 1h of slot — ${updated.currency} ${Number(updated.amount).toFixed(2)} kept).`;
      }
      setToast({ message: msg, kind: 'info' });
      load();
    } catch (e) {
      setToast({ message: e.message, kind: 'error' });
    }
  }

  async function showHistory(id) {
    if (historyFor === id) {
      setHistoryFor(null);
      return;
    }
    setHistoryFor(id);
    setHistory(await api.history(id));
  }

  function onPaid(p) {
    setPayFor(null);
    setToast({ message: `Payment successful · ${p.txnRef}`, kind: 'info' });
    load();
  }

  function paymentBadge(appt) {
    const p = payments[appt.id];
    if (!p) {
      if (appt.status === 'CANCELLED') return null;
      return <span className="pay-badge UNPAID">Unpaid</span>;
    }
    const refunded = Number(p.refundAmount || 0);
    return (
      <span className={`pay-badge ${p.status}`} title={p.txnRef}>
        {p.status === 'PAID' && `Paid · ${p.currency} ${Number(p.amount).toFixed(0)}`}
        {p.status === 'REFUNDED' && (refunded > 0
          ? `Refunded · ${p.currency} ${refunded.toFixed(0)} of ${Number(p.amount).toFixed(0)}`
          : `No refund · paid ${p.currency} ${Number(p.amount).toFixed(0)}`)}
        {p.status === 'FAILED' && 'Payment failed'}
        {p.status === 'PENDING' && 'Payment pending'}
      </span>
    );
  }

  function canPay(appt) {
    if (appt.status === 'CANCELLED') return false;
    const p = payments[appt.id];
    if (!p) return true;
    return p.status === 'FAILED';   // retry on failed
  }

  return (
    <div className="app">
      <div className="hero" style={{ padding: '30px 36px' }}>
        <span className="hero-eyebrow">📅 Your care plan</span>
        <h1 style={{ fontSize: 30 }}>My appointments</h1>
        <p style={{ margin: 0 }}>
          Status updates every 3 seconds. Cancel anytime — paid appointments are refunded
          automatically the moment you cancel.
        </p>
      </div>

      {items.length === 0 && (
        <div className="card">
          <p className="muted">No appointments yet. Head to <strong>Find a doctor</strong> to book your first visit.</p>
        </div>
      )}

      {items.map(a => (
        <Tilt3D key={a.id} max={5}>
          <div className="row">
            <div className="doc-avatar">{specialtyIcon(a.doctorName)}</div>
            <div style={{ flex: 1, minWidth: 220 }}>
              <div className="doc-name">{a.doctorName}</div>
              <div className="slot-time"><span className="dot" /> {fmt(a.slotStart)}</div>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginTop: 8, flexWrap: 'wrap' }}>
                <span className={`tag ${a.status}`}>{a.status.replaceAll('_', ' ')}</span>
                {paymentBadge(a)}
              </div>
            </div>
            {canPay(a) && a.consultationFee != null && (
              <button onClick={() => setPayFor(a)}>
                💳 Pay {a.currency || 'USD'} {Number(a.consultationFee).toFixed(0)}
              </button>
            )}
            <button className="ghost" onClick={() => showHistory(a.id)}>
              {historyFor === a.id ? 'Hide' : 'History'}
            </button>
            {a.status !== 'CANCELLED' && (
              <button className="danger" onClick={() => cancel(a.id)}>Cancel</button>
            )}
          </div>
          {historyFor === a.id && (
            <div style={{ marginTop: 16, paddingTop: 12, borderTop: '1px solid rgba(15, 37, 64, 0.08)' }}>
              <h2>Status history</h2>
              {history.map((h, i) => (
                <div className="history-item" key={i}>
                  <strong>{h.toStatus}</strong>
                  {h.fromStatus && <span className="muted"> · from {h.fromStatus}</span>}
                  <span className="muted"> · {fmt(h.at)}</span>
                  {h.note && <div className="muted">{h.note}</div>}
                </div>
              ))}
              {payments[a.id] && (
                <div className="history-item">
                  <strong>Payment</strong>
                  <div className="muted">
                    {payments[a.id].txnRef} · {payments[a.id].method} · {payments[a.id].currency} {Number(payments[a.id].amount).toFixed(2)} · {payments[a.id].status}
                    {payments[a.id].refundTxnRef && <> · refund {payments[a.id].refundTxnRef} for {payments[a.id].currency} {Number(payments[a.id].refundAmount || 0).toFixed(2)}</>}
                    {payments[a.id].status === 'REFUNDED' && !payments[a.id].refundTxnRef && <> · no refund (within 1h of slot)</>}
                  </div>
                </div>
              )}
            </div>
          )}
        </Tilt3D>
      ))}

      <PaymentModal
        appointment={payFor}
        onClose={() => setPayFor(null)}
        onPaid={onPaid}
      />
      <Toast message={toast.message} kind={toast.kind} />
    </div>
  );
}
