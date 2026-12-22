import {
  BriefcaseBusiness,
  Sparkles,
  Plus,
  Upload,
  MapPin,
  MoreHorizontal,
  SlidersHorizontal,
} from "lucide-react";

export default function Discover({ onAdd, setModal }) {
  return (
    <div className="content">
      <div className="welcome-row">
        <div>
          <div className="eyebrow">
            <Sparkles size={13} /> PERSONALIZED FOR ALEX
          </div>
          <h1>Your next great fit.</h1>
          <p className="subhead">
            12 roles match your experience and what matters to you.
          </p>
        </div>
        <button className="primary" onClick={() => setModal("upload")}>
          <Upload size={16} /> Update resume
        </button>
      </div>
      <div className="discover-hero">
        <div>
          <span className="feature-kicker">
            <Sparkles size={14} /> YOUR MATCHES, REFRESHED DAILY
          </span>
          <h2>
            Good work should
            <br />
            feel like <em>your kind of thing.</em>
          </h2>
          <p>
            These roles were matched to your product design experience, design
            systems skills, and preference for flexible teams.
          </p>
        </div>
        <div className="discover-hero-art">
          <span>✳</span>
          <i />
          <b>96%</b>
        </div>
      </div>
      <div className="discover-toolbar">
        <div>
          <h2>
            Strong matches <span className="count">12</span>
          </h2>
          <p>Sorted by how well they fit you</p>
        </div>
        <button className="secondary">
          <SlidersHorizontal size={15} /> Filters
        </button>
      </div>
      <div className="jobs-grid">
        {suggestions.map((s) => (
          <div className="job-card" key={s.company}>
            <div className="job-top">
              <span
                className="company-logo large"
                style={{ background: s.color, color: s.ink }}
              >
                {s.logo}
              </span>
              <button className="more">
                <MoreHorizontal size={18} />
              </button>
            </div>
            <span className="job-tag">
              <Sparkles size={12} />
              {s.tag}
            </span>
            <h3>{s.role}</h3>
            <b className="job-company">{s.company}</b>
            <div className="job-meta">
              <span>
                <MapPin size={14} />
                {s.location}
              </span>
              <span>
                <BriefcaseBusiness size={14} />
                {s.salary}
              </span>
            </div>
            <div className="job-match">
              <span>Resume match</span>
              <b>{s.match}%</b>
              <div className="meter">
                <i style={{ width: `${s.match}%` }} />
              </div>
            </div>
            <button className="primary full" onClick={() => onAdd(s)}>
              <Plus size={16} /> Save to tracker
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}
