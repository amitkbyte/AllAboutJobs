import {
  Check,
  CheckCircle2,
  Clock3,
  FileText,
  Link2,
  Sparkles,
  Target,
  Upload,
} from "lucide-react";
import { useEffect, useState } from "react";
import { apiUrl } from "../../shared/config/env.js";

export default function ATSMatch({ setModal, token, resumes }) {
  const [resumeId, setResumeId] = useState("");
  const [jobDescription, setJobDescription] = useState("");
  const [jobUrl, setJobUrl] = useState("");
  const [jobTitle, setJobTitle] = useState("");
  const [history, setHistory] = useState([]);
  const [report, setReport] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (resumes.length && !resumeId) setResumeId(String(resumes[0].id));
    if (!resumes.length) setResumeId("");
  }, [resumes, resumeId]);

  useEffect(() => {
    let active = true;
    fetch(apiUrl("/api/ats/reports"), {
      headers: { Authorization: `Bearer ${token}` },
    })
      .then(async (response) => {
        if (!response.ok) throw new Error("Could not load ATS reports");
        const reports = await response.json();
        if (active) {
          setHistory(reports);
          if (reports.length) setReport(reports[0]);
        }
      })
      .catch(() => {
        if (active) setError("Could not load report history.");
      });
    return () => {
      active = false;
    };
  }, [token]);

  async function runMatch(event) {
    event.preventDefault();
    setError("");
    if (!resumeId) {
      setError("Upload a PDF or DOCX resume before running a match.");
      return;
    }
    if (!jobDescription.trim() && !jobUrl.trim()) {
      setError("Paste a job description or provide a job post URL.");
      return;
    }
    setBusy(true);
    try {
      const response = await fetch(apiUrl("/api/ats/reports"), {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          resumeVersionId: Number(resumeId),
          jobUrl: jobUrl.trim() || null,
          jobDescription: jobDescription.trim() || null,
          jobTitle: jobTitle.trim() || null,
        }),
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok)
        throw new Error(data.message || "Could not create ATS report");
      setReport(data);
      setHistory((current) => [data, ...current]);
      setJobDescription("");
    } catch (requestError) {
      setError(requestError.message || "Could not create ATS report");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="content">
      <div className="welcome-row">
        <div>
          <div className="eyebrow">
            <Target size={13} /> A BETTER FIRST IMPRESSION
          </div>
          <h1>Check your fit.</h1>
          <p className="subhead">
            Compare an uploaded resume with a job description and keep each
            report.
          </p>
        </div>
        <button className="secondary" onClick={() => setModal("upload")}>
          <Upload size={15} /> Upload resume
        </button>
      </div>

      <div className="ats-layout">
        <form className="panel ats-form" onSubmit={runMatch}>
          <div className="ats-section-head">
            <span className="ats-step">1</span>
            <div>
              <h2>Your resume</h2>
              <p>Select an uploaded version to compare.</p>
            </div>
          </div>
          {resumes.length ? (
            <label className="ats-resume-select">
              <FileText size={18} />
              <select
                value={resumeId}
                onChange={(event) => setResumeId(event.target.value)}
              >
                {resumes.map((resume) => (
                  <option key={resume.id} value={resume.id}>
                    {resume.originalName} ·{" "}
                    {new Date(resume.uploadedAt).toLocaleDateString()}
                  </option>
                ))}
              </select>
            </label>
          ) : (
            <div className="ats-no-resume">
              <span>No uploaded resume yet.</span>
              <button
                type="button"
                className="text-button"
                onClick={() => setModal("upload")}
              >
                Upload PDF or DOCX <Upload size={14} />
              </button>
            </div>
          )}

          <div className="ats-section-head second">
            <span className="ats-step">2</span>
            <div>
              <h2>The job description</h2>
              <p>Paste the description or let us fetch a public job page.</p>
            </div>
          </div>
          <label className="ats-label">
            ROLE TITLE <span>OPTIONAL</span>
            <input
              className="ats-title-input"
              value={jobTitle}
              onChange={(event) => setJobTitle(event.target.value)}
              placeholder="e.g. Senior Product Designer"
            />
          </label>
          <label className="ats-label">
            JOB POST URL <span>OPTIONAL</span>
            <div className="ats-url">
              <Link2 size={15} />
              <input
                type="url"
                placeholder="https://company.com/careers/product-designer"
                value={jobUrl}
                onChange={(event) => setJobUrl(event.target.value)}
              />
            </div>
          </label>
          <div className="ats-or">
            <span /> OR <span />
          </div>
          <label className="ats-label">
            JOB DESCRIPTION
            <textarea
              placeholder="Paste responsibilities, requirements, and skills for a more useful comparison..."
              value={jobDescription}
              onChange={(event) => setJobDescription(event.target.value)}
            />
          </label>
          {error && <div className="ats-error">{error}</div>}
          <button className="primary full analyze-btn" disabled={busy}>
            <Sparkles size={16} />{" "}
            {busy ? "Analyzing resume…" : "Compare resume to this role"}
          </button>
          <p className="ats-method-note">
            The report compares extracted resume text with job requirements. Job
            pages that block access can be pasted above.
          </p>
        </form>

        <section className="panel ats-result">
          <div className="feature-kicker dark">
            <Sparkles size={14} /> YOUR MATCH REPORT
          </div>
          {report ? (
            <Report report={report} />
          ) : (
            <div className="ats-empty">
              <div>
                <Target size={23} />
              </div>
              <b>Your match report will appear here.</b>
              <p>
                Choose one of your uploaded resumes and compare it with a job
                description.
              </p>
              <span>
                <Check size={13} /> Skills overlap <i /> <Check size={13} />{" "}
                Keyword gaps
              </span>
            </div>
          )}
          <div className="ats-history">
            <div className="ats-history-head">
              <div>
                <h3>Report history</h3>
                <p>
                  {history.length} saved{" "}
                  {history.length === 1 ? "report" : "reports"}
                </p>
              </div>
              <Clock3 size={16} />
            </div>
            {history.length ? (
              history.slice(0, 8).map((item) => (
                <button
                  type="button"
                  key={item.id}
                  className={`ats-history-item ${report?.id === item.id ? "selected" : ""}`}
                  onClick={() => setReport(item)}
                >
                  <span>
                    <b>{item.jobTitle || "Job match"}</b>
                    <small>
                      {item.resumeName} ·{" "}
                      {new Date(item.createdAt).toLocaleDateString()}
                    </small>
                  </span>
                  <em>{item.matchScore}%</em>
                </button>
              ))
            ) : (
              <p className="ats-history-empty">
                Your completed comparisons will be saved here.
              </p>
            )}
          </div>
        </section>
      </div>
    </div>
  );
}

function Report({ report }) {
  return (
    <>
      <div className="ats-score">
        <div className="score-ring xxl">
          <span>{report.matchScore}</span>
        </div>
        <div>
          <b>
            {report.matchScore >= 75
              ? "Strong potential"
              : report.matchScore >= 50
                ? "Some overlap"
                : "Needs tailoring"}
          </b>
          <small>{report.summary}</small>
        </div>
      </div>
      <div className="ats-meter">
        <div className="score-line">
          <span>Keyword coverage</span>
          <b>{report.keywordCoverage}%</b>
        </div>
        <div className="meter">
          <i style={{ width: `${report.keywordCoverage}%` }} />
        </div>
      </div>
      <div className="ats-breakdown">
        <h3>Matched keywords</h3>
        <div className="ats-keyword-list">
          {report.matchedKeywords.length ? (
            report.matchedKeywords.map((term) => (
              <span className="ats-keyword matched" key={term}>
                {term}
              </span>
            ))
          ) : (
            <small>No prioritized terms matched.</small>
          )}
        </div>
        <h3>Keywords to address</h3>
        <div className="ats-keyword-list">
          {report.missingKeywords.length ? (
            report.missingKeywords.map((term) => (
              <span className="ats-keyword missing" key={term}>
                {term}
              </span>
            ))
          ) : (
            <small>All prioritized terms were found.</small>
          )}
        </div>
        <h3>Recommendations</h3>
        {report.recommendations.map((recommendation) => (
          <div key={recommendation}>
            <CheckCircle2 size={15} />
            <span>
              <small>{recommendation}</small>
            </span>
          </div>
        ))}
        {report.strengths.map((strength) => (
          <div key={strength}>
            <CheckCircle2 size={15} />
            <span>
              <small>{strength}</small>
            </span>
          </div>
        ))}
      </div>
      {report.jobUrl && (
        <a
          className="ats-report-link"
          href={report.jobUrl}
          target="_blank"
          rel="noreferrer"
        >
          Open job posting <Link2 size={13} />
        </a>
      )}
    </>
  );
}
