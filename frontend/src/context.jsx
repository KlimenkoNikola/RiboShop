import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { api } from './api';
import { dictionaries } from './i18n';

const LangContext = createContext(null);
const AuthContext = createContext(null);
const ShopContext = createContext(null);

export function LangProvider({ children }) {
  const [lang, setLangState] = useState(() => localStorage.getItem('lang') || 'bs');
  const setLang = (value) => {
    localStorage.setItem('lang', value);
    setLangState(value);
  };
  const t = useCallback((key) => {
    const value = key.split('.').reduce((node, part) => node?.[part], dictionaries[lang]);
    return value ?? key;
  }, [lang]);
  const value = useMemo(() => ({ lang, setLang, t }), [lang, t]);
  return <LangContext.Provider value={value}>{children}</LangContext.Provider>;
}

export function useLang() {
  return useContext(LangContext);
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try { return JSON.parse(localStorage.getItem('user') || 'null'); } catch { return null; }
  });
  const [ready, setReady] = useState(false);

  const logout = useCallback(() => {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    setUser(null);
  }, []);

  const applySession = (data) => {
    localStorage.setItem('token', data.token);
    localStorage.setItem('user', JSON.stringify(data.user));
    setUser(data.user);
    return data.user;
  };

  const login = async (username, password) => {
    const data = await api('/api/auth/login', { method: 'POST', body: { username, password }, auth: false });
    return applySession(data);
  };

  const register = async (payload) => {
    const data = await api('/api/auth/register', { method: 'POST', body: payload, auth: false });
    return applySession(data);
  };

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (!token) {
      setReady(true);
      return;
    }
    api('/api/auth/me')
      .then((me) => {
        localStorage.setItem('user', JSON.stringify(me));
        setUser(me);
      })
      .catch(() => logout())
      .finally(() => setReady(true));
  }, [logout]);

  useEffect(() => {
    const onLost = () => setUser(null);
    window.addEventListener('auth-lost', onLost);
    return () => window.removeEventListener('auth-lost', onLost);
  }, []);

  const value = useMemo(() => ({ user, ready, login, register, logout, setUser }), [user, ready, logout]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}

export function ShopProvider({ children }) {
  const { user } = useAuth();
  const [counts, setCounts] = useState({ cartCount: 0, favoriteCount: 0, wishlistCount: 0 });
  const refresh = useCallback(async () => {
    if (!user || user.role === 'ADMIN') {
      setCounts({ cartCount: 0, favoriteCount: 0, wishlistCount: 0 });
      return;
    }
    try {
      setCounts(await api('/api/me/summary'));
    } catch {
      setCounts({ cartCount: 0, favoriteCount: 0, wishlistCount: 0 });
    }
  }, [user]);

  useEffect(() => { refresh(); }, [refresh]);
  const value = useMemo(() => ({ counts, refresh }), [counts, refresh]);
  return <ShopContext.Provider value={value}>{children}</ShopContext.Provider>;
}

export function useShop() {
  return useContext(ShopContext);
}
