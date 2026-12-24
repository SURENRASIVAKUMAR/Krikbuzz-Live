import { Link } from 'react-router-dom';
import { Award, Calendar, Radio, Trophy } from 'lucide-react';
import BroadcastImage from '../components/BroadcastImage';
import ScrollReveal from '../components/ScrollReveal';

const TOP_FOUR_CRICKETERS = [
  {
    rank: '01',
    name: 'Sachin Tendulkar',
    jersey: '#10',
    era: 'International Career • 1989 – 2013',
    role: 'The Master Blaster • Top-Order Batting Legend',
    image: '/images/players/tendulkar.jpg',
    history:
      'Debuting in Test cricket at age 16 in November 1989, Sachin Tendulkar became cricket’s defining run-machine across 24 years and 664 international appearances. Revered for textbook balance against pace and spin alike, he anchored India’s golden era and fulfilled a lifelong dream by lifting the 2011 ICC Cricket World Cup on home soil in Mumbai.',
    careerStats: [
      { label: 'Intl. Runs', value: '34,357' },
      { label: 'Intl. Centuries', value: '100 (51 Test, 49 ODI)' },
      { label: 'Defining Honour', value: '2011 World Cup Winner' },
    ],
  },
  {
    rank: '02',
    name: 'Virat Kohli',
    jersey: '#18',
    era: 'International Career • 2008 – Present',
    role: 'Modern Chase Master • All-Format Icon',
    image: '/images/players/kohli.jpg',
    history:
      'After captaining India to the 2008 ICC U-19 World Cup title, Virat Kohli transformed modern white-ball chasing with relentless intensity and peak fitness. He holds the all-time record for the most ODI centuries, spearheaded India’s overseas Test resurgence as skipper, and delivered clutch knocks in the 2011 World Cup, 2024 T20 World Cup, and 2025 Champions Trophy triumphs.',
    careerStats: [
      { label: 'ODI Centuries', value: '50+ (All-Time Record)' },
      { label: 'Tests as Captain', value: '40 Wins (Indian Record)' },
      { label: 'Defining Honour', value: '2024 T20 WC Final POTM' },
    ],
  },
  {
    rank: '03',
    name: 'MS Dhoni',
    jersey: '#7',
    era: 'International Career • 2004 – 2019',
    role: 'Captain Cool • Wicketkeeper & Finisher',
    image: '/images/players/dhoni.jpg',
    history:
      'Emerging from Ranchi after his December 2004 ODI debut, Mahendra Singh Dhoni reshaped Indian leadership with ice-cold tactical composure and signature helicopter finishes. He remains the only captain in cricket history to win all three major ICC white-ball trophies—the 2007 World Twenty20, the 2011 ODI World Cup, and the 2013 Champions Trophy.',
    careerStats: [
      { label: 'ICC Trophies', value: '3 White-Ball Titles' },
      { label: 'ODI Runs', value: '10,773 @ 50.57 Avg' },
      { label: 'Dismissals', value: '829 Intl. Keeps' },
    ],
  },
  {
    rank: '04',
    name: 'Shivam Dube',
    jersey: '#25',
    era: 'International Career • 2019 – Present',
    role: 'Middle-Over Enforcer • Seam All-Rounder',
    image: '/images/players/dube.jpg',
    history:
      'Born in Mumbai, Shivam Dube caught national selectors’ attention by smashing five sixes in an over in domestic first-class cricket before earning his India T20I cap in November 2019. Combining towering clean power against spin with handy medium pace, he produced a vital 27 off 16 balls in Barbados to help power India to victory in the 2024 ICC Men’s T20 World Cup Final.',
    careerStats: [
      { label: 'T20I Strike Rate', value: '135+ Power Hitter' },
      { label: 'Bowling Skill', value: 'Right-Arm Medium Seam' },
      { label: 'Defining Honour', value: '2024 T20 World Champion' },
    ],
  },
];

export default function HomePage() {
  return (
    <div>
      {/* 1. Centered Project Logo & Welcome Hero */}
      <section className="home-center-hero">
        <BroadcastImage
          src="/images/home-hero-stadium.jpg"
          alt="Live international cricket match at Melbourne Cricket Ground under floodlights"
          className="home-center-bg"
          eager
        />
        <div className="home-center-scrim" aria-hidden="true" />

        <div className="home-center-content">
          <div className="home-logo-stage hero-stagger-1">
            <div className="home-logo-halo" aria-hidden="true" />
            <img
              src="/images/krikbuzz-logo.png"
              alt="Krikbuzz Live Official Logo"
              className="home-logo-main"
            />
          </div>

          <h1 className="home-hero-italic-title hero-stagger-2">
            Welcome to Krikbuzz Live
          </h1>

          <p className="home-welcome-message hero-stagger-2">
            EXPERIENCE REAL-TIME BALL-BY-BALL CRICKET BROADCASTS,
            <br />
            LIVE OVER PREDICTIONS,
            <br />
            AND VERIFIED MATCH AI INTELLIGENCE IN ONE ARENA.
          </p>

          <div className="hero-stagger-3" style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'center', gap: 12 }}>
            <Link to="/live" className="btn btn-primary btn-lg">
              <Radio size={17} /> Watch Live Match
            </Link>
            <Link
              to="/match/demo"
              className="btn btn-lg"
              style={{
                background: 'rgba(255, 255, 255, 0.14)',
                color: '#FFFFFF',
                border: '1px solid rgba(255, 255, 255, 0.28)',
              }}
            >
              Explore Scorecard
            </Link>
          </div>
        </div>
      </section>

      {/* 2. Top 4 Best Cricketers — Alternating Left / Right Career Showcase */}
      <section className="top-players-section">
        <div className="container-inner">
          <ScrollReveal>
            <div style={{ textAlign: 'center', maxWidth: 680, margin: '0 auto 42px' }}>
              <span className="eyebrow" style={{ display: 'inline-flex', alignItems: 'center', gap: 6, marginBottom: 8 }}>
                <Trophy size={13} /> Legends &amp; Champions
              </span>
              <h2 className="page-title">Top 4 Best Cricketers</h2>
              <p className="page-subtitle">
                Celebrating four iconic Indian match-winners whose records, leadership, and landmark innings shaped modern cricket history.
              </p>
            </div>
          </ScrollReveal>

          <div className="top-players-list">
            {TOP_FOUR_CRICKETERS.map((player, index) => {
              const isReversed = index % 2 === 1;
              return (
                <ScrollReveal key={player.name} delay={index * 60}>
                  <article className={`player-bio-row ${isReversed ? 'player-bio-row-reverse' : ''}`}>
                    {/* Portrait Side (Alternates Left / Right) */}
                    <div className="player-bio-media">
                      <BroadcastImage
                        src={player.image}
                        alt={`${player.name} — ${player.role}`}
                        className="player-bio-img"
                      />
                      <div className="player-bio-media-scrim" />
                      <span className="player-jersey-pill">{player.jersey}</span>
                      <div style={{ position: 'absolute', bottom: 16, left: 18, right: 18, zIndex: 2, color: '#FFFFFF' }}>
                        <span
                          className="badge"
                          style={{
                            background: 'rgba(29, 78, 216, 0.88)',
                            color: '#FFFFFF',
                            border: '1px solid rgba(255, 255, 255, 0.22)',
                          }}
                        >
                          <Award size={12} /> Rank #{player.rank}
                        </span>
                      </div>
                    </div>

                    {/* History & Career Details Side */}
                    <div className="player-bio-content">
                      <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: 10 }}>
                        <span className="badge badge-emerald">
                          <Calendar size={11} /> {player.era}
                        </span>
                      </div>

                      <div>
                        <h3 className="player-bio-name">{player.name}</h3>
                        <div className="player-bio-role">{player.role}</div>
                      </div>

                      <p className="player-bio-text">{player.history}</p>

                      <div className="player-bio-stats">
                        {player.careerStats.map((stat) => (
                          <div key={stat.label} className="player-stat-chip">
                            <div className="player-stat-label">{stat.label}</div>
                            <div className="player-stat-value">{stat.value}</div>
                          </div>
                        ))}
                      </div>
                    </div>
                  </article>
                </ScrollReveal>
              );
            })}
          </div>
        </div>
      </section>
    </div>
  );
}
