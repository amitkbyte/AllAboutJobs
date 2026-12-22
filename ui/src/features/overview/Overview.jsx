import {
  BriefcaseBusiness,
  Trash2,
  FileText,
  Search,
  Plus,
  ArrowUpRight,
  ArrowRight,
  Clock3,
  MoreHorizontal,
  Check,
  SlidersHorizontal,
  CalendarDays,
  Target,
} from "lucide-react";
import { tabs } from "../../shared/data/constants.js";
import Status from "../../shared/components/Status.jsx";

export default function Overview({
  name,
  jobs,
  recentActivity,
  filtered,
  filter,
  setFilter,
  query,
  setQuery,
  setPage,
  setModal,
  notify,
  openApplication,
}) {
  return (
    <div className="content">
      <div className="welcome-row">
        <div>
          <div className="eyebrow">
            <span className="pulse" /> MONDAY, OCTOBER 28, 2024
          </div>
          <h1>
            Good morning{name ? `, ${name.split(" ")[0]}` : ""}{" "}
            <span className="wave">✳</span>
          </h1>
          <p className="subhead">
            Your next opportunity is closer than you think.
          </p>
        </div>
        <button className="primary" onClick={() => setModal("add")}>
          <Plus size={17} /> Add application
        </button>
      </div>
      <section className="stats">
        <div className="stat-card">
          <div className="stat-top">
            <span>Total applications</span>
            <span className="stat-icon lavender">
              <BriefcaseBusiness size={17} />
            </span>
          </div>
          <strong>{jobs.length.toString().padStart(2, "0")}</strong>
          <div className="stat-foot">
            <span className="trend">↗ 18%</span> <span>vs. last month</span>
            <div className="mini-bars">
              <i />
              <i />
              <i />
              <i />
              <i />
              <i />
              <i />
            </div>
          </div>
        </div>
        <div className="stat-card">
          <div className="stat-top">
            <span>In progress</span>
            <span className="stat-icon blue">
              <Clock3 size={17} />
            </span>
          </div>
          <strong>
            {jobs
              .filter((j) => ["Applied", "Interview"].includes(j.status))
              .length.toString()
              .padStart(2, "0")}
          </strong>
          <div className="stat-foot">
            <span className="stat-note">Keep the momentum going</span>
            <div className="mini-line">⌁</div>
          </div>
        </div>
        <div className="stat-card">
          <div className="stat-top">
            <span>Interviews</span>
            <span className="stat-icon peach">
              <CalendarDays size={17} />
            </span>
          </div>
          <strong>
            {jobs
              .filter((j) => j.status === "Interview")
              .length.toString()
              .padStart(2, "0")}
          </strong>
          <div className="stat-foot">
            <span className="stat-note">You’re doing amazing</span>
            <div className="mini-bars peach-bars">
              <i />
              <i />
              <i />
              <i />
              <i />
              <i />
              <i />
            </div>
          </div>
        </div>
        <div className="stat-card">
          <div className="stat-top">
            <span>Response rate</span>
            <span className="stat-icon green">
              <Target size={17} />
            </span>
          </div>
          <strong>
            24<span className="percent">%</span>
          </strong>
          <div className="stat-foot">
            <span className="trend">↗ 6%</span> <span>above average</span>
            <div className="ring">24%</div>
          </div>
        </div>
      </section>
      <section className="lower-grid">
        <div className="panel applications-panel">
          <div className="section-head">
            <div>
              <h2>Recent applications</h2>
              <p>Every step forward counts.</p>
            </div>
            <button
              className="view-all"
              onClick={() => setPage("Applications")}
            >
              View all <ArrowRight size={14} />
            </button>
          </div>
          <div className="table-toolbar">
            <div className="tabs">
              {tabs.map((t) => (
                <button
                  className={filter === t ? "selected" : ""}
                  onClick={() => setFilter(t)}
                  key={t}
                >
                  {t}
                </button>
              ))}
            </div>
            <label className="searchbox">
              <Search size={14} />
              <input
                className="search-input"
                placeholder="Search roles..."
                value={query}
                onChange={(e) => setQuery(e.target.value)}
              />
            </label>
            <button
              className="filter-btn"
              onClick={() => notify("Showing your latest applications")}
            >
              <SlidersHorizontal size={15} />
            </button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>COMPANY & ROLE</th>
                  <th>DATE ADDED</th>
                  <th>STATUS</th>
                  <th>MATCH</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {filtered.slice(0, 5).map((j, i) => (
                  <tr key={j.company}>
                    <td>
                      <div className="company-cell">
                        <span
                          className="company-logo"
                          style={{ background: j.color, color: j.ink }}
                        >
                          {j.logo}
                        </span>
                        <span>
                          <b>{j.role}</b>
                          <small>
                            {j.company} <span>·</span> {j.location}
                          </small>
                        </span>
                      </div>
                    </td>
                    <td className="date-cell">{j.date}</td>
                    <td>
                      <Status status={j.status} />
                    </td>
                    <td>
                      <span className="match-pill">{j.match}%</span>
                    </td>
                    <td>
                      <button
                        className="more"
                        onClick={() => openApplication(j, "overview-details")}
                        aria-label={`View ${j.company} application`}
                      >
                        <MoreHorizontal size={17} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {filtered.length === 0 && (
              <div className="empty">No applications match your search.</div>
            )}
          </div>
        </div>
        <div className="panel activity-panel">
          <div className="section-head">
            <div>
              <h2>Activity</h2>
              <p>Your journey, at a glance.</p>
            </div>
            <button className="more">
              <MoreHorizontal size={18} />
            </button>
          </div>
          <div className="timeline">
            {recentActivity?.length ? recentActivity.slice(0, 8).map((item) => {
              const added = item.action === "ADDED";
              const deleted = item.action === "DELETED";
              const Icon = deleted ? Trash2 : added ? BriefcaseBusiness : Check;
              return (
                <div className="timeline-item" key={item.id}>
                  <div className={`timeline-icon ${deleted ? "orange-t" : added ? "purple" : "blue-t"}`}>
                    <Icon size={14} />
                  </div>
                  <div>
                    <b>{item.details || `Application ${item.action.toLowerCase()}`}</b>
                    <p>{item.company} · {item.role}</p>
                    <small>{new Date(item.createdAt).toLocaleString()}</small>
                  </div>
                </div>
              );
            }) : <div className="history-empty">Application changes will appear here.</div>}
          </div>
          <button
            className="activity-link"
            onClick={() => notify(recentActivity?.length ? "Showing your latest application activity" : "No application activity yet")}
          >
            See all activity <ArrowRight size={14} />
          </button>
        </div>
      </section>
      <footer className="footer">
        <span>Made for the work you want to do.</span>
        <span>
          © 2026 Clean Feed <span className="foot-dot">·</span> Your next
          chapter, on your terms.
        </span>
      </footer>
    </div>
  );
}
