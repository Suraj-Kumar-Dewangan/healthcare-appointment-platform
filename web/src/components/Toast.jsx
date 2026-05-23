import React from 'react';

export default function Toast({ message, kind = 'info' }) {
  if (!message) return null;
  return <div className={`toast ${kind === 'error' ? 'error' : ''}`}>{message}</div>;
}
