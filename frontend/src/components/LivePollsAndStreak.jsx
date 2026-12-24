import { useState } from 'react';
import { Link } from 'react-router-dom';
import { CheckCircle2, Flame, Trophy, Vote } from 'lucide-react';
import { voteFanPoll } from '../services/matchService';
import { useAuth } from '../context/AuthContext';
import { getApiErrorMessage } from '../services/api';

export function StreakBadge({ streak = 0, tier = null, multiplier = 1 }) {
  if (!streak || streak < 2) {
    if (streak === 1) {
      return (
        <span className="streak-pill" style={{ background: 'rgba(37, 99, 235, 0.14)', border: '1px solid rgba(37, 99, 235, 0.4)', color: '#60A5FA' }}>
          1x Streak Active
        </span>
      );
    }
    return null;
  }

  let cls = 'streak-warm';
  let label = tier || 'Warm Streak';
  if (streak >= 7) {
    cls = 'streak-master';
    label = tier || 'Prediction Master';
  } else if (streak >= 5) {
    cls = 'streak-hot';
    label = tier || 'Hot Streak';
  } else if (streak >= 3) {
    cls = 'streak-fire';
    label = tier || 'On Fire';
  }

  return (
    <span className={`streak-pill ${cls}`}>
      {streak >= 7 ? <Trophy size={12} /> : <Flame size={12} />}
      <span>{multiplier}x • {label} ({streak})</span>
    </span>
  );
}

export function LivePollsBoard({ matchId, polls = [], onPollVoted }) {
  const { isAuthenticated } = useAuth();
  const [votingPollId, setVotingPollId] = useState(null);
  const [pollError, setPollError] = useState('');

  const handleVote = async (pollId, optionLabel) => {
    setPollError('');
    setVotingPollId(pollId);
    try {
      const updated = await voteFanPoll(matchId, pollId, optionLabel);
      onPollVoted?.(updated);
    } catch (err) {
      setPollError(getApiErrorMessage(err, 'Unable to record your vote.'));
    } finally {
      setVotingPollId(null);
    }
  };

  return (
    <section className="broadcast-module" aria-label="Head-to-Head Live Fan Polls">
      <div className="broadcast-header">
        <div>
          <span className="broadcast-pill-orange" style={{ marginBottom: 6 }}>
            <Vote size={12} /> F7 • Real-Time Fan Engagement
          </span>
          <h2 className="broadcast-title">Live Head-to-Head Fan Polls</h2>
        </div>

        <span className="broadcast-pill-cyan">
          WebSocket Live Totals
        </span>
      </div>

      {pollError && <div className="alert-error">{pollError}</div>}

      {!isAuthenticated && (
        <div
          style={{
            marginBottom: 14,
            padding: '10px 14px',
            borderRadius: 12,
            background: 'rgba(37, 99, 235, 0.22)',
            border: '1px solid rgba(34, 211, 238, 0.34)',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 10,
            flexWrap: 'wrap',
            fontSize: '0.84rem',
          }}
        >
          <span>Sign in to cast your one-click live poll vote across matches.</span>
          <Link to="/login" className="btn btn-primary btn-sm">Sign In to Vote</Link>
        </div>
      )}

      {polls.length === 0 ? (
        <div style={{ color: 'rgba(248,250,252,0.7)', padding: 16, textAlign: 'center' }}>
          No active fan polls for this fixture yet.
        </div>
      ) : (
        <div className="polls-grid">
          {polls.map((poll) => {
            const hasVoted = Boolean(poll.myVote);
            return (
              <div key={poll.id} className="poll-card-dark">
                <div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, marginBottom: 8 }}>
                    <span className="broadcast-pill-cyan" style={{ fontSize: '0.66rem' }}>
                      Over #{poll.overNumber} • {poll.status}
                    </span>
                    <span className="mono" style={{ fontSize: '0.76rem', color: 'rgba(248,250,252,0.72)' }}>
                      {poll.totalVotes} vote{poll.totalVotes === 1 ? '' : 's'}
                    </span>
                  </div>
                  <h3 style={{ margin: 0, fontSize: '1.02rem', fontWeight: 700, color: '#F8FAFC' }}>
                    {poll.question}
                  </h3>
                </div>

                <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                  {(poll.options || []).map((opt) => {
                    const isMine = poll.myVote === opt.label;
                    return (
                      <button
                        key={opt.label}
                        type="button"
                        className={`poll-option-btn ${isMine ? 'selected' : ''}`}
                        disabled={!isAuthenticated || hasVoted || votingPollId === poll.id || poll.status !== 'OPEN'}
                        onClick={() => handleVote(poll.id, opt.label)}
                      >
                        <div className="poll-option-fill" style={{ width: `${opt.percentage || 0}%` }} />
                        <span style={{ position: 'relative', zIndex: 2, display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                          {isMine && <CheckCircle2 size={14} color="#39FF88" />}
                          {opt.label}
                        </span>
                        <span className="mono" style={{ position: 'relative', zIndex: 2, fontSize: '0.8rem', color: isMine ? '#39FF88' : '#22D3EE' }}>
                          {opt.percentage?.toFixed(0) || 0}% ({opt.votes})
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}
