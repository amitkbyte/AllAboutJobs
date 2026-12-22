import {
  BriefcaseBusiness,
  Sparkles,
  Plus,
  Upload,
  MapPin,
  MoreHorizontal,
  SlidersHorizontal,
  Mail,
} from "lucide-react";
import { suggestions } from "../../shared/data/constants.js";

export default function Discover({ emailLeads = [], onAdd, setModal }) {
  return (
    <div className="content">
      <div className="welcome-row">
        <div>
          <div className="eyebrow">
            <Sparkles size={13} /> PERSONALIZED FOR ALEX
          </div>
          <h1>Your next great fit.</h1>
          <p className="subhead">
            {suggestions.length + emailLeads.length} roles and leads are ready to explore.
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
          <h2>Discover opportunities <span className="count">{suggestions.length + emailLeads.length}</span></h2>
          <p>Sorted by how well they fit you</p>
        </div>
        <button className="secondary">
          <SlidersHorizontal size={15} /> Filters
        </button>
      </div>
      {emailLeads.length > 0 && (
        <section className="email-leads-section">
          <div className="discover-toolbar">
            <div>
              <h2>From your email <span className="count">{emailLeads.length}</span></h2>
              <p>Recruiter messages and job opportunities found in Gmail.</p>
            </div>
          </div>
          <div className="jobs-grid">
            {emailLeads.map((lead) => (
              <article className="job-card email-lead-card" key={`email-${lead.id}`}>
                <div className="job-top">
                  <span className="company-logo large">{lead.company?.slice(0, 1)?.toUpperCase() || "E"}</span>
                  <span className="job-tag"><Mail size={12} /> {lead.source || "Email"}</span>
                </div>
                <h3>{lead.role}</h3>
                <b className="job-company">{lead.company}</b>
                <div className="job-meta email-lead-meta">
                  <span>{lead.senderName ? `From ${lead.senderName}` : "Recruiter or job email"}</span>
                  <span>{new Date(lead.receivedAt).toLocaleDateString()}</span>
                </div>
                <p className="email-lead-subject">{lead.subject}</p>
                <a className="email-lead-link" href={lead.sourceUrl} target="_blank" rel="noreferrer">View source email</a>
                <button className="primary full" onClick={() => onAdd({
                  company: lead.company,
                  role: lead.role,
                  jobType: "Full-time",
                  location: "Not specified",
                  match: 0,
                  matchScore: 0,
                  sourceUrl: lead.sourceUrl || null,
                })}>
                  <Plus size={16} /> Save to tracker
                </button>
              </article>
            ))}
          </div>
        </section>
      )}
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
