import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Bot, CheckCircle2, Sparkles } from 'lucide-react';
import { fetchInningsSummaries } from '../services/matchService';
import PageVisualBanner from '../components/PageVisualBanner';
import { ArenaLoader } from '../components/Skeleton';
import { getApiErrorMessage } from '../services/api';

export default function InningsSummaryPage() {
  const { id = 'demo' } = useParams();
  const [summaries, setSummaries] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    setLoading(true);
    setError('');
    fetchInningsSummaries(id)
      .then(setSummaries)
      .catch((err) => setError(getApiErrorMessage(err, 'Unable to load innings summary.')))
      .finally(() => setLoading(false));
  }, [id]);

  return (
    <div>
      <PageVisualBanner
        image="/images/signup-action.jpg"
        alt="Cricket match innings highlights under stadium floodlights"
        objectPosition="center 22%"
        accent="emerald"
        eyebrow="Post-Innings Digest"
        title="AI Innings Summaries"
        subtitle={`Automated Gemini match recaps and three verified highlights for fixture ${id}`}
        actions={
          <>
            <Link to={`/match/${id}`} className="btn btn-secondary btn-sm">
              <ArrowLeft size={14} /> Match Centre
            </Link>
            <Link to="/match/demo/summary" className={`btn btn-sm ${id === 'demo' ? 'btn-primary' : 'btn-secondary'}`}>
              Live Demo
            </Link>
            <Link
              to="/match/ind-eng-t20-series/summary"
              className={`btn btn-sm ${id === 'ind-eng-t20-series' ? 'btn-orange' : 'btn-secondary'}`}
            >
              IND vs ENG Result
            </Link>
          </>
        }
      />

      {error && <div className="alert-error">{error}</div>}

      {loading ? (
        <ArenaLoader label="Retrieving AI innings summary & match highlights..." />
      ) : summaries.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 40 }}>
          <Bot size={30} color="var(--accent-emerald)" style={{ marginBottom: 10 }} />
          <h3 style={{ margin: '0 0 8px' }}>No Completed Innings Yet</h3>
          <p style={{ margin: '0 0 18px', color: 'var(--text-muted)' }}>
            When an innings finishes in match <span className="mono">{id}</span>, the AI summary and 3 verified highlights generate automatically.
          </p>
          <Link to="/match/ind-eng-t20-series/summary" className="btn btn-orange">
            View Completed Match Summary (IND vs ENG)
          </Link>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          {summaries.map((s) => (
            <div key={s.inningsNumber} className="card card-emerald">
              <div className="card-header">
                <h2 className="card-title">
                  <Sparkles size={18} color="var(--accent-emerald)" />
                  Innings {s.inningsNumber} — {s.teamName}
                </h2>
                <span className="badge badge-emerald">{s.source}</span>
              </div>
              <p style={{ fontSize: '0.98rem', lineHeight: 1.65, color: 'var(--text-secondary)' }}>
                {s.summaryText}
              </p>

              <h3 className="eyebrow" style={{ marginTop: 18, marginBottom: 10 }}>
                3 Verified Highlights
              </h3>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 9, marginBottom: 16 }}>
                {(s.highlights || []).map((h, idx) => (
                  <div
                    key={idx}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 10,
                      padding: '11px 14px',
                      borderRadius: 12,
                      background: 'var(--bg-surface-elevated)',
                      border: '1px solid var(--border-subtle)',
                    }}
                  >
                    <CheckCircle2 size={16} color="var(--accent-emerald)" />
                    <span>{h}</span>
                  </div>
                ))}
              </div>

              {s.verifiedStats && (
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 18, fontSize: '0.86rem', color: 'var(--text-muted)', borderTop: '1px solid var(--border-subtle)', paddingTop: 12 }}>
                  <span>Score: <strong className="mono" style={{ color: 'var(--text-primary)' }}>{s.verifiedStats.score}</strong></span>
                  <span>Overs: <strong className="mono" style={{ color: 'var(--text-primary)' }}>{s.verifiedStats.overs}</strong></span>
                  <span>Run Rate: <strong className="mono" style={{ color: 'var(--accent-emerald)' }}>{s.verifiedStats.runRate}</strong></span>
                  <span>Extras: <strong className="mono">{s.verifiedStats.extras}</strong></span>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
