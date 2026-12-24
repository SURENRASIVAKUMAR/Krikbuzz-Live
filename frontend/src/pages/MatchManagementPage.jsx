import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Play, RefreshCw } from 'lucide-react';
import { fetchMatches, simulateDelivery } from '../services/matchService';
import PageVisualBanner from '../components/PageVisualBanner';
import api, { getApiErrorMessage } from '../services/api';

export default function MatchManagementPage() {
  const [matches, setMatches] = useState([]);
  const [statusMsg, setStatusMsg] = useState('');
  const [error, setError] = useState('');

  const refresh = () => {
    fetchMatches().then(setMatches).catch(() => {});
  };

  useEffect(() => {
    refresh();
  }, []);

  const toggleStatus = async (matchId, nextStatus) => {
    setError('');
    setStatusMsg('');
    try {
      await api.patch(`/api/admin/matches/${encodeURIComponent(matchId)}/status`, { status: nextStatus });
      setStatusMsg(`Updated ${matchId} status to ${nextStatus}`);
      refresh();
    } catch (err) {
      setError(getApiErrorMessage(err));
    }
  };

  const triggerSim = async (matchId) => {
    setError('');
    setStatusMsg('');
    try {
      await simulateDelivery(matchId, { count: 1 });
      setStatusMsg(`Simulated delivery for ${matchId}`);
      refresh();
    } catch (err) {
      setError(getApiErrorMessage(err));
    }
  };

  return (
    <div>
      <PageVisualBanner
        image="/images/signup-bg.jpg"
        alt="Golden-hour international cricket oval"
        accent="amber"
        eyebrow="Fixture Studio"
        title="Match Lifecycle Management"
        subtitle="Manage fixture states between upcoming, live broadcast, and completed innings."
        actions={
          <>
            <Link to="/admin" className="btn btn-secondary btn-sm">
              <ArrowLeft size={14} /> Operations Console
            </Link>
            <button type="button" className="btn btn-primary btn-sm" onClick={refresh}>
              <RefreshCw size={14} /> Refresh
            </button>
          </>
        }
      />

      {error && <div className="alert-error">{error}</div>}
      {statusMsg && <div className="alert-success">{statusMsg}</div>}

      <div className="card">
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Match ID</th>
                <th>Title</th>
                <th>Status</th>
                <th>Score</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {matches.map((m) => (
                <tr key={m.id}>
                  <td className="mono">{m.id}</td>
                  <td style={{ fontWeight: 700, color: 'var(--text-primary)' }}>{m.title}</td>
                  <td>
                    <span className={`badge ${m.status === 'LIVE' ? 'badge-live' : m.status === 'UPCOMING' ? 'badge-orange' : 'badge-emerald'}`}>
                      {m.status}
                    </span>
                  </td>
                  <td className="mono">{m.innings1Score || '0/0'} ({m.innings1Overs || '0.0'})</td>
                  <td>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <button type="button" className="btn btn-primary btn-sm" onClick={() => triggerSim(m.id)}>
                        <Play size={12} /> Sim
                      </button>
                      {m.status !== 'LIVE' && (
                        <button type="button" className="btn btn-secondary btn-sm" onClick={() => toggleStatus(m.id, 'LIVE')}>
                          Set LIVE
                        </button>
                      )}
                      {m.status === 'LIVE' && (
                        <button type="button" className="btn btn-orange btn-sm" onClick={() => toggleStatus(m.id, 'COMPLETED')}>
                          Complete
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
