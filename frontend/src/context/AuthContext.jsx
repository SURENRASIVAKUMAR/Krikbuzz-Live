import { createContext, useContext, useEffect, useState } from 'react';
import { fetchCurrentUser, loginUser, signupUser, updateUserProfile } from '../services/authService';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const saved = localStorage.getItem('krikbuzz_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });
  const [token, setToken] = useState(() => localStorage.getItem('krikbuzz_token'));
  const [loading, setLoading] = useState(Boolean(localStorage.getItem('krikbuzz_token')));

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }
    fetchCurrentUser()
      .then((me) => {
        setUser(me);
        localStorage.setItem('krikbuzz_user', JSON.stringify(me));
      })
      .catch(() => {
        localStorage.removeItem('krikbuzz_token');
        localStorage.removeItem('krikbuzz_user');
        setToken(null);
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, [token]);

  const persistSession = (authData) => {
    localStorage.setItem('krikbuzz_token', authData.token);
    localStorage.setItem('krikbuzz_user', JSON.stringify(authData.user));
    setToken(authData.token);
    setUser(authData.user);
    return authData.user;
  };

  const login = async (credentials) => {
    const data = await loginUser(credentials);
    return persistSession(data);
  };

  const signup = async (payload) => {
    const data = await signupUser(payload);
    return persistSession(data);
  };

  const updateProfile = async (payload) => {
    const updated = await updateUserProfile(payload);
    localStorage.setItem('krikbuzz_user', JSON.stringify(updated));
    setUser(updated);
    return updated;
  };

  const refreshUser = async () => {
    if (!token) return null;
    try {
      const me = await fetchCurrentUser();
      localStorage.setItem('krikbuzz_user', JSON.stringify(me));
      setUser(me);
      return me;
    } catch {
      return null;
    }
  };

  const logout = () => {
    localStorage.removeItem('krikbuzz_token');
    localStorage.removeItem('krikbuzz_user');
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        loading,
        isAuthenticated: Boolean(token && user),
        isAdmin: user?.role === 'ADMIN',
        login,
        signup,
        updateProfile,
        refreshUser,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
