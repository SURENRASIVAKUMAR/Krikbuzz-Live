import api from './api';

export async function fetchMatches() {
  const { data } = await api.get('/api/matches');
  return data.matches || [];
}

export async function fetchMatchDetail(matchId) {
  const { data } = await api.get(`/api/matches/${encodeURIComponent(matchId)}`);
  return data;
}

export async function fetchBallsSince(matchId, since = 0) {
  const { data } = await api.get(`/api/matches/${encodeURIComponent(matchId)}/balls`, {
    params: { since },
  });
  return data.balls || [];
}

export async function simulateDelivery(matchId, payload = {}) {
  const { data } = await api.post(`/api/matches/${encodeURIComponent(matchId)}/simulate`, payload);
  return data;
}

export async function submitPrediction(matchId, { innings, over, bucket }) {
  const { data } = await api.post(`/api/matches/${encodeURIComponent(matchId)}/predictions`, {
    innings,
    over,
    bucket,
  });
  return data;
}

export async function fetchMyPredictions(matchId) {
  const { data } = await api.get(`/api/matches/${encodeURIComponent(matchId)}/predictions/me`);
  return data.predictions || [];
}

export async function fetchLeaderboard(matchId) {
  const { data } = await api.get(`/api/matches/${encodeURIComponent(matchId)}/leaderboard`);
  return data.leaderboard || [];
}

export async function fetchChatHistory(matchId) {
  const { data } = await api.get(`/api/matches/${encodeURIComponent(matchId)}/chat`);
  return data.messages || [];
}

export async function sendChatMessage(matchId, text) {
  const { data } = await api.post(`/api/matches/${encodeURIComponent(matchId)}/chat`, { text });
  return data;
}

export async function askMatchAi(matchId, question) {
  const { data } = await api.post(`/api/matches/${encodeURIComponent(matchId)}/ask`, { question });
  return data;
}

export async function fetchInningsSummaries(matchId) {
  const { data } = await api.get(`/api/matches/${encodeURIComponent(matchId)}/summaries`);
  return data.summaries || [];
}

export async function fetchWinProbability(matchId) {
  const { data } = await api.get(`/api/matches/${encodeURIComponent(matchId)}/analytics/win-probability`);
  return data;
}

export async function fetchBattingBreakdown(matchId, innings) {
  const { data } = await api.get(`/api/matches/${encodeURIComponent(matchId)}/analytics/batting-breakdown`, {
    params: innings ? { innings } : {},
  });
  return data;
}

export async function fetchFanPolls(matchId) {
  const { data } = await api.get(`/api/matches/${encodeURIComponent(matchId)}/polls`);
  return data.polls || [];
}

export async function voteFanPoll(matchId, pollId, option) {
  const { data } = await api.post(`/api/matches/${encodeURIComponent(matchId)}/polls/${pollId}/vote`, { option });
  return data;
}
