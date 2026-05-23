import React, { useEffect, useMemo, useState } from 'react';
import { api } from '../api/client.js';
import Toast from '../components/Toast.jsx';
import Tilt3D from '../components/Tilt3D.jsx';

function fmt(iso) {
  if (!iso) return '—';
  return new Date(iso).toLocaleString(undefined, {
    month: 'short', day: 'numeric', year: 'numeric',
    hour: 'numeric', minute: '2-digit',
  });
}

function methodIcon(m) {
  return m === 'CARD' ? '💳' : m === 'UPI' ? '📱' : '👛';
}

export default function Billing() {
  const [items, setItems] = useState([]);
  const [toast, setToast] = useState({ message: '', kind: 'info' });

  async function load() {
    try {
      const r = await api.payments();
      setItems(r);
    } catch (e) {
      setToast({ message: e.message, kind: 'error' });
    }
  }
  useEffect(() => { load(); }, []);

  const totals = useMemo(() => {
    let spent = 0, refunded = 0;
    for (const p of items) {
      const n = Number(p.amount);
      if (p.status === 'PAID')     spent += n;
      if (p.status === 'REFUNDED') refunded += n;
    }
    return { spent, refunded, net: spent - refunded };
  }, [items]);

  return (
    <div className="app">
      <div className="hero" style={{ padding: '30px 36px' }}>
        <span className="hero-eyebrow">💳 Billing</span>
        <h1 style={{ fontSize: 30 }}>Payments &amp; receipts</h1>
        <p style={{ margin: 0 }}>
          Every payment you've made. Cancellations refund automatically — refunds show
          up here next to the original charge.
        </p>
        <div className="hero-stats">
          <div className="hero-stat">
            <div className="n">${totals.spent.toFixed(2)}</div>
            <div className="l">Total charged</div>
          </div>
          <div className="hero-stat">
            <div className="n">${totals.refunded.toFixed(2)}</div>
            <div className="l">Refunded</div>
          </div>
          <div className="hero-stat">
            <div className="n">${totals.net.toFixed(2)}</div>
            <div className="l">Net paid</div>
          </div>
        </div>
      </div>

      <div className="section-title">Transaction history</div>

      {items.length === 0 && (
        <div className="card"><p className="muted">No payments yet. Book and pay for an appointment to see receipts here.</p></div>
      )}

      {items.map(p => (
        <Tilt3D key={p.id} max={4}>
          <div className="row">
            <div className="doc-avatar" style={{ fontSize: 24 }}>{methodIcon(p.method)}</div>
            <div style={{ flex: 1, minWidth: 240 }}>
              <div className="doc-name">
                {p.status === 'REFUNDED' ? 'Refund' : p.status === 'FAILED' ? 'Failed charge' : 'Payment'}
                <span className="muted" style={{ fontWeight: 400, marginLeft: 8 }}>
                  · Appointment #{p.appointmentId}
                </span>
              </div>
              <div className="doc-spec">
                {p.method} {p.method === 'CARD' ? '· ending 4242' : ''}
              </div>
              <div className="muted" style={{ marginTop: 6, fontSize: 12, fontFamily: 'ui-monospace, monospace' }}>
                {p.status === 'REFUNDED' ? p.refundTxnRef : p.txnRef}
              </div>
              <div className="muted" style={{ marginTop: 4, fontSize: 12 }}>
                {p.status === 'REFUNDED' ? `Refunded ${fmt(p.refundedAt)}` :
                 p.status === 'PAID'     ? `Paid ${fmt(p.paidAt)}` :
                 `Created ${fmt(p.createdAt)}`}
              </div>
            </div>
            <div style={{ textAlign: 'right' }}>
              <div style={{
                fontSize: 22, fontWeight: 700,
                color: p.status === 'REFUNDED' ? '#1d4ed8'
                     : p.status === 'PAID'    ? '#047857'
                     : p.status === 'FAILED'  ? '#b91c1c' : '#0f2540',
                letterSpacing: '-0.01em'
              }}>
                {p.status === 'REFUNDED' ? '−' : p.status === 'PAID' ? '+' : ''}
                {p.currency} {Number(p.amount).toFixed(2)}
              </div>
              <span className={`pay-badge ${p.status}`} style={{ marginTop: 6 }}>
                {p.status}
              </span>
            </div>
          </div>
        </Tilt3D>
      ))}

      <Toast message={toast.message} kind={toast.kind} />
    </div>
  );
}
