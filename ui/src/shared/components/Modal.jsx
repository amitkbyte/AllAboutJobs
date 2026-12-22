import { apiUrl } from "../config/env.js";
import {
  BriefcaseBusiness,
  FileText,
  Plus,
  ArrowRight,
  Upload,
  Link2,
  X,
  ExternalLink,
  FileUp,
} from "lucide-react";
import { useState } from "react";

export default function Modal({
  kind,
  close,
  setKind,
  add,
  update,
  remove,
  upload,
  application,
  notify,
  onAuth,
  hideEdit,
}) {
  const [file, setFile] = useState(null),
    [authName, setAuthName] = useState(""),
    [authEmail, setAuthEmail] = useState(""),
    [authPassword, setAuthPassword] = useState(""),
    [authError, setAuthError] = useState(""),
    [authBusy, setAuthBusy] = useState(false);
  const [company, setCompany] = useState(application?.company || ""),
    [role, setRole] = useState(application?.role || ""),
    [url, setUrl] = useState(application?.sourceUrl || ""),
    [jobType, setJobType] = useState(
      application?.jobType || application?.type || "Full-time",
    ),
    [location, setLocation] = useState(application?.location || ""),
    [status, setStatus] = useState(application?.status || "Applied"),
    [matchScore, setMatchScore] = useState(
      application?.matchScore ?? application?.match ?? 80,
    ),
    [notes, setNotes] = useState(application?.notes || "");
  const isUpload = kind === "upload",
    isAuth = kind === "login" || kind === "signup",
    isEdit = kind === "edit",
    isDetails = kind === "details" || kind === "overview-details",
    isDelete = kind === "delete";
  const label = (text, value, set, placeholder = "", type = "text") => (
    <label className="modal-label">
      {text}
      <input
        type={type}
        value={value}
        onChange={(e) => set(e.target.value)}
        placeholder={placeholder}
      />
    </label>
  );
  const save = () => {
    if (!company.trim() || !role.trim()) {
      notify("Add a company and role to continue");
      return;
    }
    const data = {
      company: company.trim(),
      role: role.trim(),
      jobType,
      location: location.trim() || "Not specified",
      sourceUrl: url.trim() || null,
      status,
      matchScore: Number(matchScore) || 0,
      notes: notes.trim() || null,
    };
    isEdit
      ? update(application.id, data)
      : add({
          ...data,
          type: jobType,
          url: data.sourceUrl,
          match: data.matchScore,
        });
  };
  return (
    <div
      className="modal-backdrop"
      onMouseDown={(e) => e.target === e.currentTarget && close()}
    >
      <div className={`modal ${isEdit || isDetails ? "wide-modal" : ""}`}>
        <button className="modal-close" onClick={close} aria-label="Close">
          <X size={18} />
        </button>
        {isDetails && application ? (
          <>
            <div className="modal-icon">
              <FileText size={20} />
            </div>
            <h2>{application.role}</h2>
            <p>
              {application.company} · {application.jobType || application.type}{" "}
              · {application.location}
            </p>
            <div className="application-detail-grid">
              <div>
                <small>STATUS</small>
                <b>{application.status}</b>
              </div>
              <div>
                <small>RESUME MATCH</small>
                <b>{application.matchScore ?? application.match ?? "—"}%</b>
              </div>
              <div>
                <small>DATE ADDED</small>
                <b>{application.date}</b>
              </div>
            </div>
            {application.notes && (
              <div className="detail-notes">
                <small>NOTES</small>
                <p>{application.notes}</p>
              </div>
            )}
            {application.sourceUrl && (
              <a
                className="detail-link"
                href={application.sourceUrl}
                target="_blank"
                rel="noreferrer"
              >
                <Link2 size={14} /> Open job posting <ExternalLink size={13} />
              </a>
            )}
            <div className="detail-actions">
              <button className="secondary" onClick={close}>
                Close
              </button>
              {!hideEdit && (
                <button className="secondary" onClick={() => setKind("edit")}>
                  Edit details
                </button>
              )}
              <button
                className="danger-button"
                onClick={() => setKind("delete")}
              >
                Delete
              </button>
            </div>
          </>
        ) : null}
        {isDelete && application ? (
          <>
            <div className="modal-icon danger-icon">
              <X size={20} />
            </div>
            <h2>Delete this application?</h2>
            <p>
              This will remove {application.role} at {application.company} from
              your tracker.
            </p>
            <div className="detail-actions">
              <button className="secondary" onClick={close}>
                Keep application
              </button>
              <button
                className="danger-button"
                onClick={() => remove(application.id)}
              >
                Delete application
              </button>
            </div>
          </>
        ) : null}
        {isAuth || isUpload || (!isDetails && !isDelete) ? (
          <>
            <div className="modal-icon">
              {isUpload ? (
                <FileUp size={20} />
              ) : isAuth ? (
                <BriefcaseBusiness size={20} />
              ) : isEdit ? (
                <FileText size={20} />
              ) : (
                <Plus size={20} />
              )}
            </div>
            <h2>
              {isAuth
                ? kind === "login"
                  ? "Welcome back."
                  : "Make room for what’s next."
                : isUpload
                  ? "Give your resume a refresh."
                  : isEdit
                    ? "Edit application."
                    : "Add an application."}
            </h2>
            <p>
              {isAuth
                ? "Sign in to pick up right where you left off."
                : isUpload
                  ? "Upload a PDF or DOCX and we’ll update your profile and job matches."
                  : isEdit
                    ? "Update the details and notes for this opportunity."
                    : "Keep every opportunity in one place. Add a role you’re pursuing."}
            </p>
            {isAuth ? (
              <>
                {kind === "signup" &&
                  label("Full name", authName, setAuthName, "Your name")}
                <label className="modal-label">
                  Email address
                  <input
                    type="email"
                    autoComplete="email"
                    value={authEmail}
                    onChange={(e) => setAuthEmail(e.target.value)}
                    placeholder="you@example.com"
                  />
                </label>
                <label className="modal-label">
                  Password
                  <input
                    type="password"
                    autoComplete={
                      kind === "login" ? "current-password" : "new-password"
                    }
                    value={authPassword}
                    onChange={(e) => setAuthPassword(e.target.value)}
                    placeholder={
                      kind === "signup"
                        ? "At least 8 characters"
                        : "Your password"
                    }
                  />
                </label>
                {authError && <div className="auth-error">{authError}</div>}
              </>
            ) : isUpload ? (
              <label className="dropzone">
                <input
                  type="file"
                  accept=".pdf,.docx,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                  onChange={(e) => setFile(e.target.files[0])}
                />
                <Upload size={22} />
                <b>{file ? file.name : "Drop your resume here"}</b>
                <span>
                  {file
                    ? "Ready to upload"
                    : "or click to browse · PDF or DOCX, up to 10 MB"}
                </span>
              </label>
            ) : (
              <>
                <div className="form-columns">
                  {label("Company", company, setCompany, "e.g. Figma")}
                  {label("Role title", role, setRole, "e.g. Product Designer")}
                </div>
                <div className="form-columns">
                  {label("Job type", jobType, setJobType, "Full-time")}
                  {label("Location", location, setLocation, "Remote")}
                </div>
                {label(
                  "Job post URL",
                  url,
                  setUrl,
                  "https://company.com/careers/role",
                  "url",
                )}
                <div className="form-columns">
                  <label className="modal-label">
                    Status
                    <select
                      value={status}
                      onChange={(e) => setStatus(e.target.value)}
                    >
                      {[
                        "Saved",
                        "Applied",
                        "Interview",
                        "Offer",
                        "Rejected",
                      ].map((s) => (
                        <option key={s}>{s}</option>
                      ))}
                    </select>
                  </label>
                  <label className="modal-label">
                    Resume match (%)
                    <input
                      type="number"
                      min="0"
                      max="100"
                      value={matchScore}
                      onChange={(e) => setMatchScore(e.target.value)}
                    />
                  </label>
                </div>
                <label className="modal-label">
                  Notes
                  <textarea
                    rows="3"
                    maxLength="4000"
                    value={notes}
                    onChange={(e) => setNotes(e.target.value)}
                    placeholder="Interview details, follow-up reminders, or other notes"
                  />
                </label>
              </>
            )}
            <button
              className="primary full"
              onClick={async () => {
                if (isAuth) {
                  setAuthError("");
                  setAuthBusy(true);
                  try {
                    const res = await fetch(apiUrl(`/api/auth/${kind}`), {
                      method: "POST",
                      headers: { "Content-Type": "application/json" },
                      body: JSON.stringify(
                        kind === "signup"
                          ? {
                              fullName: authName,
                              email: authEmail,
                              password: authPassword,
                            }
                          : { email: authEmail, password: authPassword },
                      ),
                    });
                    const data = await res.json().catch(() => ({}));
                    if (!res.ok)
                      throw new Error(
                        data.message || "Unable to authenticate. Try again.",
                      );
                    onAuth(data);
                    notify(
                      kind === "signup"
                        ? "Your account is ready"
                        : "Welcome back",
                    );
                    close();
                  } catch (e) {
                    setAuthError(
                      e.message ||
                        "The API could not be reached. Is the backend running?",
                    );
                  } finally {
                    setAuthBusy(false);
                  }
                  return;
                }
                if (isUpload) {
                  if (file) {
                    await upload(file);
                  } else notify("Choose a PDF or DOCX resume first");
                } else save();
              }}
              disabled={authBusy}
            >
              {isAuth
                ? authBusy
                  ? "Please wait…"
                  : kind === "login"
                    ? "Log in"
                    : "Create account"
                : isUpload
                  ? "Upload resume"
                  : isEdit
                    ? "Save changes"
                    : "Add to applications"}{" "}
              <ArrowRight size={15} />
            </button>
            <small className="modal-note">
              {isUpload
                ? "Your documents are private and only visible to you."
                : "You can update the status at any time."}
            </small>
          </>
        ) : null}
      </div>
    </div>
  );
  // Placeholder handlers are replaced below by parent callbacks passed through props.
}
