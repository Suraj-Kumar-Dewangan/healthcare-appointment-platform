import React, { useState } from 'react';
import { api } from '../api/client.js';

export default function PaymentModal({ appointment, onClose, onPaid }) {
  const [method, setMethod] = useState('CARD');
  const [card, setCard] = useState('4242 4242 4242 4242');
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState('');

  if (!appointment) return null;
  const fee = appointment.consultationFee;
  const currency = appointment.currency || 'USD';

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setErr('');
    try {
      const last4 = card.replace(/\D/g, '').slice(-4);
      const p = await api.pay(appointment.id, { method, card_last4: last4 });
      if (p.status === 'FAILED') {
        setErr('Payment was declined by the issuer. Try a different method.');
      } else {
        onPaid(p);
      }
    } catch (ex) {
      setErr(ex.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={e => e.stopPropagation()}>
        <div className="modal-head">
          <div>
            <div className="muted" style={{ fontSize: 12, textTransform: 'uppercase', letterSpacing: '0.06em' }}>
              Pay for appointment
            </div>
            <h2 style={{ margin: '4px 0 0' }}>{appointment.doctorName}</h2>
          </div>
          <button className="icon-close" onClick={onClose} aria-label="Close">×</button>
        </div>

        <div className="amount-banner">
          <div className="muted">Total due</div>
          <div className="amount">{currency} {Number(fee).toFixed(2)}</div>
          <div className="muted" style={{ fontSize: 12 }}>Refundable on cancellation</div>
        </div>

        <form onSubmit={submit}>
          <label>Payment method</label>
          <div className="method-row">
            {['CARD', 'UPI', 'WALLET'].map(m => (
              <button
                type="button"
                key={m}
                className={`method ${method === m ? 'active' : ''}`}
                onClick={() => setMethod(m)}
              >
                {m === 'CARD' ? '💳 Card' : m === 'UPI' ? '📱 UPI' : '👛 Wallet'}
              </button>
            ))}
          </div>

          {method === 'CARD' && (
            <>
              <label>Card number (mock)</label>
              <input value={card} onChange={e => setCard(e.target.value)} maxLength={19} />
              <div className="muted" style={{ fontSize: 12, marginTop: -8, marginBottom: 14 }}>
                Demo only — no real charge is made.
              </div>
            </>
          )}

          <button disabled={busy} style={{ width: '100%' }}>
            {busy ? 'Processing…' : `Pay ${currency} ${Number(fee).toFixed(2)}`}
          </button>
        </form>

        {err && <p style={{ color: '#dc2626', marginTop: 12, fontSize: 13 }}>{err}</p>}
      </div>
    </div>
  );
}
