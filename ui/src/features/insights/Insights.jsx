import { BriefcaseBusiness, Target, CalendarDays } from "lucide-react";
import { useMemo, useState } from "react";

const dayMs = 24 * 60 * 60 * 1000;
const dateKey = (date) => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
};
const dateInput = (date) => dateKey(date);
const displayDate = (value) =>
  new Date(`${value}T12:00:00`).toLocaleDateString(undefined, {
    month: "short",
    day: "numeric",
  });

export default function Insights({ jobs }) {
  const today = new Date();
  const [endDate, setEndDate] = useState(dateInput(today));
  const [startDate, setStartDate] = useState(
    dateInput(new Date(today.getTime() - 29 * dayMs)),
  );
  const validRange = startDate && endDate && startDate <= endDate &&
    (new Date(`${endDate}T12:00:00`) - new Date(`${startDate}T12:00:00`)) / dayMs < 366;

  const rangeJobs = useMemo(() => {
    if (!validRange) return [];
    return jobs.filter((job) => {
      const created = job.createdAt || job.date;
      if (!created) return false;
      const date = dateKey(new Date(created));
      return date >= startDate && date <= endDate;
    });
  }, [jobs, startDate, endDate, validRange]);

  const chartData = useMemo(() => {
    if (!validRange) return [];
    const start = new Date(`${startDate}T12:00:00`);
    const end = new Date(`${endDate}T12:00:00`);
    const count = Math.floor((end - start) / dayMs) + 1;
    if (count > 366) return [];
    const days = Array.from({ length: count }, (_, index) => {
      const day = new Date(start.getTime() + index * dayMs);
      const key = dateKey(day);
      return {
        key,
        label: displayDate(key),
        count: rangeJobs.filter((job) => dateKey(new Date(job.createdAt || job.date)) === key).length,
      };
    });
    const max = Math.max(1, ...days.map((day) => day.count));
    const points = days.map((day, index) => ({
      ...day,
      x: days.length === 1 ? 300 : (index / (days.length - 1)) * 600,
      y: 170 - (day.count / max) * 150,
    }));
    const line = points.map((point) => `${point.x},${point.y}`).join(" ");
    const fill = points.length ? `0,190 ${line} 600,190` : "";
    const labelIndices = [0, 1, 2, 3, 4].map((index) =>
      Math.round((index * (days.length - 1)) / 4),
    );
    return { days, points, max, line, fill, labels: [...new Set(labelIndices)].map((index) => days[index]) };
  }, [startDate, endDate, validRange, rangeJobs]);

  const interviews = rangeJobs.filter((job) => ["Interview", "Offer"].includes(job.status)).length;
  const interviewRate = rangeJobs.length ? Math.round((interviews / rangeJobs.length) * 100) : 0;
  const bestMatch = rangeJobs.reduce((best, job) =>
    Number(job.match ?? job.matchScore ?? 0) > Number(best?.match ?? best?.matchScore ?? 0) ? job : best, null);

  const setLast30Days = () => {
    const end = new Date();
    setEndDate(dateInput(end));
    setStartDate(dateInput(new Date(end.getTime() - 29 * dayMs)));
  };

  return (
    <div className="content">
      <div className="welcome-row">
        <div>
          <div className="eyebrow">YOUR SEARCH, IN PERSPECTIVE</div>
          <h1>Look how far you’ve come.</h1>
          <p className="subhead">Application activity from your tracker, for the dates you choose.</p>
        </div>
        <div className="insight-date-controls">
          <label>From <input aria-label="Start date" type="date" value={startDate} max={endDate || undefined} onChange={(event) => setStartDate(event.target.value)} /></label>
          <label>To <input aria-label="End date" type="date" value={endDate} min={startDate || undefined} onChange={(event) => setEndDate(event.target.value)} /></label>
          <button className="secondary" onClick={setLast30Days}><CalendarDays size={15} /> Last 30 days</button>
        </div>
      </div>
      <div className="stats insight-stats">
        <div className="stat-card">
          <div className="stat-top"><span>Applications tracked</span><BriefcaseBusiness size={17} /></div>
          <strong>{validRange ? rangeJobs.length : "—"}</strong>
          <div className="stat-foot">Created in selected date range</div>
        </div>
        <div className="stat-card">
          <div className="stat-top"><span>Interview rate</span><CalendarDays size={17} /></div>
          <strong>{validRange ? `${interviewRate}%` : "—"}</strong>
          <div className="stat-foot">Interviews and offers in this range</div>
        </div>
        <div className="stat-card">
          <div className="stat-top"><span>Best match</span><Target size={17} /></div>
          <strong>{bestMatch ? <>{bestMatch.match ?? bestMatch.matchScore ?? 0}<span className="percent">%</span></> : "—"}</strong>
          <div className="stat-foot">{bestMatch ? `${bestMatch.company} · ${bestMatch.role}` : "No applications in this range"}</div>
        </div>
      </div>
      <div className="insight-columns">
        <div className="panel chart-panel">
          <h2>Application activity</h2>
          <p>Applications added per day in the selected period.</p>
          {!validRange || !chartData.days ? (
            <div className="insight-empty">Choose a valid date range of up to one year.</div>
          ) : (
            <div className="chart">
              <div className="y-labels">{[4, 3, 2, 1, 0].map((step) => <span key={step}>{Math.ceil((chartData.max * step) / 4)}</span>)}</div>
              <div className="chart-area">
                <div className="grid-lines">{[0, 1, 2, 3, 4].map((line) => <i key={line} />)}</div>
                <svg viewBox="0 0 600 190" preserveAspectRatio="none" role="img" aria-label="Applications added per day">
                  <defs><linearGradient id="insight-fill" x1="0" x2="0" y1="0" y2="1"><stop stopColor="#6956d8" stopOpacity=".22" /><stop offset="1" stopColor="#6956d8" stopOpacity="0" /></linearGradient></defs>
                  <polygon points={chartData.fill} fill="url(#insight-fill)" />
                  {chartData.points.length > 1 && <polyline points={chartData.line} fill="none" stroke="#6b59dc" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />}
                  {chartData.points.length === 1 && <circle cx="300" cy={chartData.points[0].y} r="4" fill="#6b59dc" />}
                </svg>
                <div className="x-labels">{chartData.labels.map((day) => <span key={day.key}>{day.label}</span>)}</div>
              </div>
            </div>
          )}
        </div>
        <div className="panel insight-summary">
          <h2>Search snapshot</h2>
          <p>Current status of applications created in this period.</p>
          {["Saved", "Applied", "Interview", "Offer"].map((status, index) => (
            <div className="snapshot-row" key={status}>
              <span><i className={`snap-dot ${["lavender-dot", "blue-dot", "peach-dot", "green-dot"][index]}`} />{status === "Interview" ? "Interviewing" : status}</span>
              <b>{validRange ? rangeJobs.filter((job) => job.status === status).length : "—"}</b>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
