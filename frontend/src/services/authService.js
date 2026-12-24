import api from './api';

export async function signupUser({ name, email, password }) {
  const { data } = await api.post('/api/auth/signup', { name, email, password });
  return data;
}

export async function loginUser({ email, password }) {
  const { data } = await api.post('/api/auth/login', { email, password });
  return data;
}

export async function fetchCurrentUser() {
  const { data } = await api.get('/api/auth/me');
  return data;
}

export async function updateUserProfile(payload) {
  const { data } = await api.put('/api/auth/profile', payload);
  return data;
}
