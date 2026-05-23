import React, { createContext, useContext, useEffect, useState } from 'react';
import { api } from '../api/client.js';

const AuthCtx = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('user');
    const jwt = localStorage.getItem('jwt');
    return (raw && jwt) ? JSON.parse(raw) : null;
  });

  useEffect(() => {
    if (user) localStorage.setItem('user', JSON.stringify(user));
    else localStorage.removeItem('user');
  }, [user]);

  async function login(email, password) {
    const r = await api.login({ email, password });
    localStorage.setItem('jwt', r.token);
    setUser({ userId: r.userId, email: r.email, fullName: r.fullName, role: r.role });
  }

  async function register(email, password, fullName) {
    const r = await api.register({ email, password, fullName });
    localStorage.setItem('jwt', r.token);
    setUser({ userId: r.userId, email: r.email, fullName: r.fullName, role: r.role });
  }

  function logout() {
    localStorage.removeItem('jwt');
    setUser(null);
  }

  return (
    <AuthCtx.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthCtx.Provider>
  );
}

export function useAuth() {
  return useContext(AuthCtx);
}
