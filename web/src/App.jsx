import React from 'react';
import { Routes, Route, Navigate, Link, useNavigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './auth/AuthContext.jsx';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import Slots from './pages/Slots.jsx';
import Appointments from './pages/Appointments.jsx';
import Orbs from './components/Orbs.jsx';

function Nav() {
  const { user, logout } = useAuth();
  const nav = useNavigate();
  if (!user) return null;
  return (
    <nav>
      <Link to="/slots" className="brand" style={{ padding: 0 }}>
        <div className="brand-mark">🩺</div>
        <span>CareBook</span>
      </Link>
      <span style={{ width: 8 }} />
      <Link to="/slots">Find a doctor</Link>
      <Link to="/appointments">My appointments</Link>
      <span className="spacer" />
      <span className="user">👋 {user.fullName}</span>
      <button className="ghost" onClick={() => { logout(); nav('/login'); }}>Sign out</button>
    </nav>
  );
}

function Guarded({ children }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return children;
}

function Shell() {
  return (
    <>
      <Orbs />
      <Nav />
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/slots" element={<Guarded><Slots /></Guarded>} />
        <Route path="/appointments" element={<Guarded><Appointments /></Guarded>} />
        <Route path="*" element={<Navigate to="/slots" replace />} />
      </Routes>
    </>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <Shell />
    </AuthProvider>
  );
}
