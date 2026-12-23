import { useEffect, useMemo, useRef, useState } from "react";
import { BriefcaseBusiness, Sparkles, Plus, Upload, MapPin, Mail, RefreshCw, ExternalLink, Search, SlidersHorizontal } from "lucide-react";
import { apiUrl } from "../../shared/config/env.js";

function formatDate(value) {
  if (!value) return "Date unavailable";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? "Date unavailable" : date.toLocaleDateString();
}

export default function Discover({ emailLeads = [], user, token, onAdd, setModal }) {
  const [webJobs, setWebJobs] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [sourceFilter, setSourceFilter] = useState("All sources");
  const [sortBy, setSortBy] = useState("Newest first");
  const [query, setQuery] = useState("");
  const [locationQuery, setLocationQuery] = useState("");
  const [minimumMatch, setMinimumMatch] = useState("0");
  const [postedWithin, setPostedWithin] = useState("Any time");
  const initialLoadComplete = useRef(false);
  const requestSequence = useRef(0);

  const loadJobs = async (refresh = false) => {
    if (!token) return;
    const requestId = ++requestSequence.current;
    setLoading(true);
    setError("");
    try {
      const params = new URLSearchParams();
      if (refresh) params.set("refresh", "true");
      if (query.trim()) params.set("search", query.trim());
      if (locationQuery.trim()) params.set("location", locationQuery.trim());
      if (minimumMatch !== "0") params.set("minMatch", minimumMatch);
      if (postedWithin !== "Any time") {
        const start = new Date();
        start.setDate(start.getDate() - Number(postedWithin));
        params.set("from", start.toISOString());
      }
      params.set("sort", sortBy === "Best match" ? "match" : "date");
      const response = await fetch(apiUrl(`/api/discovery/jobs?${params}`), {
        headers: { Authorization: `Bearer ${token}` },
      });
      const data = await response.json().catch(() => []);
      if (!response.ok) throw new Error(data.message || "Could not fetch company career board jobs");
      if (requestId === requestSequence.current) setWebJobs(Array.isArray(data) ? data : []);
    } catch (e) {
      if (requestId === requestSequence.current) setError(e.message || "Could not fetch jobs");
    } finally {
      if (requestId === requestSequence.current) setLoading(false);
    }
  };

  useEffect(() => {
    initialLoadComplete.current = false;
    loadJobs(true).finally(() => { initialLoadComplete.current = true; });
  }, [token, user?.preferredCompanies, user?.preferredRoles]);
  useEffect(() => {
    if (!initialLoadComplete.current) return undefined;
    const timer = setTimeout(() => loadJobs(false), 250);
    return () => clearTimeout(timer);
  }, [query, locationQuery, minimumMatch, postedWithin, sortBy]);

  const opportunities = useMemo(() => {
    const web = webJobs.map((job) => ({
      key: job.id,
      kind: "company",
      company: job.company,
      role: job.role,
      location: job.location || "Location not listed",
      date: job.postedAt,
      sourceLabel: job.source,
      matchScore: job.matchScore,
      summary: job.summary,
      url: job.sourceUrl,
      onSave: () => onAdd({ company: job.company, role: job.role, jobType: "Full-time", location: job.location || "Not specified", match: job.matchScore || 0, matchScore: job.matchScore || 0, sourceUrl: job.sourceUrl }),
    }));
    const email = emailLeads.map((lead) => ({
      key: `email-${lead.id}`,
      kind: "email",
      company: lead.company || "Company not specified",
      role: lead.role || "Job opportunity",
      location: lead.senderName ? `From ${lead.senderName}` : "Recruiter or job email",
      date: lead.receivedAt,
      sourceLabel: lead.source || "Email",
      summary: lead.subject || "Job opportunity received by email",
      url: lead.sourceUrl,
      onSave: () => onAdd({ company: lead.company || "Unknown company", role: lead.role || "Job opportunity", jobType: "Full-time", location: "Not specified", match: 0, matchScore: 0, sourceUrl: lead.sourceUrl || null }),
    }));
    const dateLimit = postedWithin === "Any time" ? null : Date.now() - Number(postedWithin) * 86400000;
    const all = [...web, ...email].filter((item) => {
      if (sourceFilter !== "All sources" && (sourceFilter === "Company career pages" ? item.kind !== "company" : item.kind !== "email")) return false;
      const searchable = `${item.company} ${item.role} ${item.location} ${item.summary}`.toLowerCase();
      if (query.trim() && !query.toLowerCase().trim().split(/\s+/).every((term) => searchable.includes(term))) return false;
      if (locationQuery.trim() && !item.location.toLowerCase().includes(locationQuery.toLowerCase().trim())) return false;
      if (Number(minimumMatch) > 0 && (item.matchScore || 0) < Number(minimumMatch)) return false;
      if (dateLimit && (!item.date || new Date(item.date).getTime() < dateLimit)) return false;
      return true;
    });
    all.sort((a, b) => {
      if (sortBy === "Best match") return (b.matchScore || 0) - (a.matchScore || 0);
      return (new Date(b.date || 0).getTime() || 0) - (new Date(a.date || 0).getTime() || 0);
    });
    return all;
  }, [webJobs, emailLeads, sourceFilter, sortBy, query, locationQuery, minimumMatch, postedWithin, onAdd]);

  return (
    <div className="content">
      <div className="welcome-row">
        <div>
          <div className="eyebrow"><Sparkles size={13} /> OPEN OPPORTUNITIES</div>
          <h1>Jobs worth a closer look.</h1>
          <p className="subhead">{opportunities.length} opportunities from watched company career pages and your email.</p>
        </div>
        <div className="discover-actions">
          <button className="secondary" onClick={() => loadJobs(true)} disabled={loading}><RefreshCw size={15} /> {loading ? "Checking…" : "Refresh company jobs"}</button>
          <button className="primary" onClick={() => setModal("upload")}><Upload size={16} /> Update resume</button>
        </div>
      </div>
      <div className="discover-hero">
        <div>
          <span className="feature-kicker"><Sparkles size={14} /> MATCHED TO YOUR SEARCH</span>
          <h2>Opportunities from<br /><em>your chosen sources.</em></h2>
          <p>Company postings are compared with your latest uploaded resume. Email opportunities appear alongside them, sorted by date.</p>
        </div>
        <div className="discover-hero-art"><span>✳</span><i /><b>{webJobs.length} jobs</b></div>
      </div>
      <div className="discover-toolbar">
        <div><h2>Open opportunities <span className="count">{opportunities.length}</span></h2><p>Filter by source or sort by match and date.</p></div>
        <div className="opportunity-controls">
          <select aria-label="Filter opportunities by source" value={sourceFilter} onChange={(e) => setSourceFilter(e.target.value)}>
            <option>All sources</option><option>Company career pages</option><option>Email</option>
          </select>
          <select aria-label="Sort opportunities" value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
            <option>Newest first</option><option>Best match</option>
          </select>
        </div>
      </div>
      <div className="opportunity-search panel">
        <label className="opportunity-search-field"><Search size={16} /><input aria-label="Search job titles, companies, skills, and descriptions" value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search roles, companies, skills, or keywords" /></label>
        <label><MapPin size={15} /><input aria-label="Filter by location" value={locationQuery} onChange={(e) => setLocationQuery(e.target.value)} placeholder="Location" /></label>
        <label><SlidersHorizontal size={15} /><select aria-label="Minimum resume match" value={minimumMatch} onChange={(e) => setMinimumMatch(e.target.value)}><option value="0">Any match</option><option value="25">25%+</option><option value="50">50%+</option><option value="75">75%+</option></select></label>
        <label><select aria-label="Filter by posting date" value={postedWithin} onChange={(e) => setPostedWithin(e.target.value)}><option>Any time</option><option value="7">Past 7 days</option><option value="30">Past 30 days</option><option value="90">Past 90 days</option></select></label>
      </div>
      {!user?.preferredCompanies?.trim() && (
        <div className="panel discovery-empty"><h3>Add company career pages to get started</h3><p>In Settings, add public Greenhouse, Lever, SmartRecruiters, or Ashby board URLs for companies you’re interested in.</p></div>
      )}
      {error && <div className="panel discovery-empty"><p>{error}</p></div>}
      {opportunities.length === 0 && user?.preferredCompanies?.trim() && !loading && !error && (
        <div className="panel discovery-empty"><h3>No open opportunities found yet</h3><p>We couldn’t find public postings for the boards you added. Check the board URLs in Settings or try refreshing.</p></div>
      )}
      <div className="jobs-grid">
        {opportunities.map((job) => (
          <article className="job-card" key={job.key}>
            <div className="job-top"><span className="company-logo large">{job.company?.slice(0, 1)?.toUpperCase() || "J"}</span><span className="job-tag">{job.kind === "email" ? <Mail size={12} /> : <BriefcaseBusiness size={12} />} {job.sourceLabel}</span></div>
            <h3>{job.role}</h3><b className="job-company">{job.company}</b>
            <div className="job-meta"><span><MapPin size={14} />{job.location}</span><span>{formatDate(job.date)}</span></div>
            {job.kind === "company" && <div className="job-match"><span>Resume match</span><b>{job.matchScore}%</b><div className="meter"><i style={{ width: `${job.matchScore}%` }} /></div></div>}
            <p className="opportunity-summary">{job.summary || "Open role from a watched source."}</p>
            {job.url && <a className="email-lead-link" href={job.url} target="_blank" rel="noreferrer"><ExternalLink size={13} /> Open original posting</a>}
            <button className="primary full" onClick={job.onSave}><Plus size={16} /> Save to tracker</button>
          </article>
        ))}
      </div>
      {emailLeads.length === 0 && <p className="discovery-note"><Mail size={14} /> Email leads will appear here when Gmail finds a recruiter message or job opportunity.</p>}
    </div>
  );
}
