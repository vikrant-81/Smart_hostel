import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import api, { unwrap } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const raw = localStorage.getItem('scos_user');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [selectedHostel, setSelectedHostel] = useState(() => {
    try {
      const raw = localStorage.getItem('scos_selected_hostel');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('scos_token')));

  const selectHostel = useCallback((hostel) => {
    setSelectedHostel(hostel);
    if (hostel) {
      localStorage.setItem('scos_selected_hostel', JSON.stringify(hostel));
    } else {
      localStorage.removeItem('scos_selected_hostel');
    }
  }, []);

  const clearSelectedHostel = useCallback(() => {
    setSelectedHostel(null);
    localStorage.removeItem('scos_selected_hostel');
  }, []);

  const refreshMe = useCallback(async () => {
    const token = localStorage.getItem('scos_token');
    if (!token) {
      setLoading(false);
      return;
    }
    try {
      const me = unwrap(await api.get('/auth/me'));
      setUser(me);
      localStorage.setItem('scos_user', JSON.stringify(me));
    } catch {
      localStorage.removeItem('scos_token');
      localStorage.removeItem('scos_user');
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshMe();
  }, [refreshMe]);

  const login = async (username, password) => {
    const data = unwrap(await api.post('/auth/login', { username, password }));
    localStorage.setItem('scos_token', data.token);
    localStorage.setItem('scos_user', JSON.stringify(data.user));
    setUser(data.user);
    return data;
  };

  const logout = async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // ignore
    } finally {
      localStorage.removeItem('scos_token');
      localStorage.removeItem('scos_user');
      setUser(null);
    }
  };

  const hasPermission = useCallback(
    (perm) => {
      if (!user) return false;
      if (user.roles?.includes('SUPER_ADMIN')) return true;
      return Boolean(user.permissions?.includes(perm));
    },
    [user]
  );

  const hasAnyPermission = useCallback(
    (perms = []) => perms.some((p) => hasPermission(p)),
    [hasPermission]
  );

  const hasRole = useCallback(
    (role) => Boolean(user?.roles?.includes(role)),
    [user]
  );

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        selectedHostel,
        selectHostel,
        clearSelectedHostel,
        login,
        logout,
        refreshMe,
        hasPermission,
        hasAnyPermission,
        hasRole
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
