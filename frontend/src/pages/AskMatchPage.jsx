import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Bot, Mic, Send } from 'lucide-react';
import { askMatchAi } from '../services/matchService';
import { useAuth } from '../context/AuthContext';
import { getApiErrorMessage } from '../services/api';
import PageVisualBanner from '../components/PageVisualBanner';

const SUGGESTED_QUESTIONS = [
  'What is the current team score?',
  'Who is the top scorer?',
  'How many wickets have fallen?',
  'What is the current run rate?',
  'How many runs were scored in the last over?',
  'Who is currently batting?',
  'What is the current match situation?',
];

export default function AskMatchPage({ matchId = 'demo' }) {
  const { isAuthenticated } = useAuth();
  const [question, setQuestion] = useState('');
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(false);
  const [listening, setListening] = useState(false);
  const [error, setError] = useState('');

  const SpeechRecognition =
    typeof window !== 'undefined'
      ? window.SpeechRecognition || window.webkitSpeechRecognition
      : null;

  const startVoiceInput = () => {
    if (!SpeechRecognition) return;
    const recognition = new SpeechRecognition();
    recognition.lang = 'en-US';
    recognition.interimResults = false;
    setListening(true);
    recognition.onresult = (event) => {
      const transcript = event.results?.[0]?.[0]?.transcript || '';
      if (transcript) setQuestion(transcript);
      setListening(false);
    };
    recognition.onerror = () => setListening(false);
    recognition.onend = () => setListening(false);
    recognition.start();
  };

  const submitQuestion = async (qText) => {
    const trimmed = qText.trim();
    if (!trimmed) return;
    setError('');
    setLoading(true);
    try {
      const res = await askMatchAi(matchId, trimmed);
      setHistory((prev) => [
        ...prev,
        {
          id: Date.now(),
          question: trimmed,
          answer: res.answer,
          source: res.source,
        },
      ]);
      setQuestion('');
    } catch (err) {
      setError(getApiErrorMessage(err, 'Unable to reach Ask the Match AI.'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      <PageVisualBanner
        image="/images/ai-analytics.jpg"
        alt="AI cricket stadium analytics trajectory arcs"
        accent="sky"
        eyebrow="Gemini Match Copilot"
        title="Ask the Match AI"
        subtitle={`Query real-time verified match totals, batters, wickets, and over insights for ${matchId}`}
        badges={[{ className: 'badge-emerald', content: 'Database Grounded' }]}
      />

      <div className="dashboard-split">
        <div className="card" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          {!isAuthenticated ? (
            <div style={{ textAlign: 'center', padding: 32 }}>
              <Bot size={34} color="var(--accent-emerald)" style={{ marginBottom: 10 }} />
              <h3 style={{ margin: '0 0 8px' }}>Sign In to Query Match AI</h3>
              <p style={{ color: 'var(--text-muted)', marginBottom: 16 }}>
                Ask live questions about scores, top batters, wickets, run rates, and recent overs.
              </p>
              <Link to="/login" className="btn btn-primary">
                Log In to Ask AI
              </Link>
            </div>
          ) : (
            <>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 12, minHeight: 300, maxHeight: 460, overflowY: 'auto', paddingRight: 4 }}>
                {history.length === 0 && !loading && (
                  <div style={{ margin: 'auto', textAlign: 'center', color: 'var(--text-muted)', padding: 24 }}>
                    <Bot size={32} color="var(--accent-emerald)" style={{ marginBottom: 8 }} />
                    <div style={{ fontWeight: 700, color: 'var(--text-primary)', marginBottom: 4 }}>
                      Krikbuzz AI Assistant Ready
                    </div>
                    <div>Choose a quick prompt on the right or ask your own match question below.</div>
                  </div>
                )}

                {history.map((item) => (
                  <div key={item.id} style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                    <div
                      style={{
                        alignSelf: 'flex-end',
                        background: 'var(--accent-primary)',
                        color: '#FFFFFF',
                        borderRadius: 14,
                        padding: '10px 15px',
                        maxWidth: '85%',
                        fontWeight: 600,
                      }}
                    >
                      {item.question}
                    </div>
                    <div
                      className="score-pop"
                      style={{
                        alignSelf: 'flex-start',
                        background: 'var(--bg-surface-elevated)',
                        border: '1px solid var(--border-emerald)',
                        borderRadius: 14,
                        padding: '12px 15px',
                        maxWidth: '90%',
                      }}
                    >
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: '0.72rem', color: 'var(--accent-emerald)', fontWeight: 800, marginBottom: 5 }}>
                        <Bot size={13} /> MATCH AI • {item.source}
                      </div>
                      <div style={{ lineHeight: 1.6 }}>{item.answer}</div>
                    </div>
                  </div>
                ))}

                {loading && (
                  <div
                    style={{
                      alignSelf: 'flex-start',
                      background: 'var(--bg-surface-elevated)',
                      border: '1px solid var(--border-subtle)',
                      borderRadius: 14,
                      padding: '12px 16px',
                      display: 'flex',
                      alignItems: 'center',
                      gap: 10,
                    }}
                  >
                    <div className="typing-dots" aria-label="AI thinking">
                      <span />
                      <span />
                      <span />
                    </div>
                    <span style={{ fontSize: '0.84rem', color: 'var(--text-muted)' }}>
                      Checking verified MySQL telemetry...
                    </span>
                  </div>
                )}
              </div>

              {error && <div className="alert-error">{error}</div>}

              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  submitQuestion(question);
                }}
                style={{ display: 'flex', gap: 10 }}
              >
                <input
                  type="text"
                  className="input"
                  placeholder="Ask e.g. Who is the top scorer?"
                  value={question}
                  onChange={(e) => setQuestion(e.target.value)}
                  disabled={loading}
                />
                {SpeechRecognition && (
                  <button
                    type="button"
                    className={`icon-btn ${listening ? 'badge-live' : ''}`}
                    onClick={startVoiceInput}
                    title="Voice question"
                    aria-label="Ask by voice"
                    disabled={loading}
                  >
                    <Mic size={16} />
                  </button>
                )}
                <button type="submit" className="btn btn-primary" disabled={loading || !question.trim()}>
                  <Send size={15} />
                  {loading ? 'Analyzing...' : 'Ask'}
                </button>
              </form>
            </>
          )}
        </div>

        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Suggested Questions</h2>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {SUGGESTED_QUESTIONS.map((q) => (
              <button
                key={q}
                type="button"
                className="btn btn-secondary"
                style={{ justifyContent: 'flex-start', textAlign: 'left' }}
                disabled={!isAuthenticated || loading}
                onClick={() => submitQuestion(q)}
              >
                {q}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
