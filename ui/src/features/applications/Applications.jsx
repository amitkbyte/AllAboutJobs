import { Search, Plus, MoreHorizontal } from "lucide-react";
import { useState } from "react";
import Status from "../../shared/components/Status.jsx";

export default function Applications({
  jobs,
  query,
  setQuery,
  setModal,
  updateStatus,
  openApplication,
}) {
  const [f, setF] = useState("All");
  const list = jobs.filter(
    (j) =>
      (f === "All" || j.status === f) &&
      `${j.company} ${j.role}`.toLowerCase().includes(query.toLowerCase()),
  );
  return (
    <div className="content">
      <div className="welcome-row">
        <div>
          <div className="eyebrow">YOUR JOB SEARCH</div>
          <h1>Applications</h1>
          <p className="subhead">
            A clear view of every opportunity you’re pursuing.
          </p>
        </div>
        <button className="primary" onClick={() => setModal("add")}>
          <Plus size={17} /> Add application
        </button>
      </div>
      <div className="panel full-panel">
        <div className="application-controls">
          <div className="tabs">
            {["All", "Saved", "Applied", "Interview", "Offer", "Rejected"].map(
              (x) => (
                <button
                  key={x}
                  className={f === x ? "selected" : ""}
                  onClick={() => setF(x)}
                >
                  {x}
                </button>
              ),
            )}
          </div>
          <label className="searchbox">
            <Search size={14} />
            <input
              placeholder="Search applications..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
          </label>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>COMPANY & ROLE</th>
                <th>LOCATION</th>
                <th>DATE ADDED</th>
                <th>STATUS</th>
                <th>MATCH</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {list.map((j) => (
                <tr key={j.id}>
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
                          {j.company} <span>·</span> {j.type}
                        </small>
                      </span>
                    </div>
                  </td>
                  <td className="date-cell">{j.location}</td>
                  <td className="date-cell">{j.date}</td>
                  <td>
                    <select
                      className={`status-select ${j.status.toLowerCase()}`}
                      value={j.status}
                      onChange={(e) => updateStatus(j.id, e.target.value)}
                    >
                      {[
                        "Saved",
                        "Applied",
                        "Interview",
                        "Offer",
                        "Rejected",
                      ].map((s) => (
                        <option>{s}</option>
                      ))}
                    </select>
                  </td>
                  <td>
                    <span className="match-pill">{j.match}%</span>
                  </td>
                  <td>
                    <button
                      className="more"
                      onClick={() => openApplication(j)}
                      aria-label={`View ${j.company} application`}
                    >
                      <MoreHorizontal size={17} />
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {list.length === 0 && (
            <div className="empty">No applications here yet.</div>
          )}
        </div>
      </div>
    </div>
  );
}
