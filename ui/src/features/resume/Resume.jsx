import { apiUrl } from "../../shared/config/env.js";
import { FileText, Upload, Clock3, ExternalLink, FileUp } from "lucide-react";
import { useEffect, useState } from "react";

export default function Resume({ resumes, token, setModal, notify }) {
  const [selectedId, setSelectedId] = useState(null),
    [previewUrl, setPreviewUrl] = useState(""),
    [docxText, setDocxText] = useState(""),
    [loading, setLoading] = useState(false),
    [previewError, setPreviewError] = useState("");
  const selected =
    resumes.find((r) => r.id === selectedId) || resumes[0] || null;
  useEffect(() => {
    setSelectedId(null);
  }, [resumes]);
  useEffect(() => {
    if (!selected || !token) {
      setPreviewUrl("");
      setDocxText("");
      return;
    }
    let active = true;
    let objectUrl = "";
    setLoading(true);
    setPreviewError("");
    setDocxText("");
    fetch(apiUrl(`/api/resumes/${selected.id}/file`), {
      headers: { Authorization: `Bearer ${token}` },
    })
      .then(async (response) => {
        if (!response.ok) throw new Error("This resume preview is unavailable");
        const blob = await response.blob();
        if (!active) return;
        if (selected.contentType === "application/pdf") {
          objectUrl = URL.createObjectURL(blob);
          setPreviewUrl(objectUrl);
        } else {
          const textResponse = await fetch(
            apiUrl(`/api/resumes/${selected.id}/preview`),
            { headers: { Authorization: `Bearer ${token}` } },
          );
          if (!textResponse.ok)
            throw new Error("Could not create a preview for this DOCX file");
          setDocxText(await textResponse.text());
          objectUrl = URL.createObjectURL(blob);
          setPreviewUrl(objectUrl);
        }
      })
      .catch((error) => {
        if (active) setPreviewError(error.message);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [selected?.id, token]);
  const current = selected || null;
  return (
    <div className="content">
      <div className="welcome-row">
        <div>
          <div className="eyebrow">YOUR CAREER TOOLKIT</div>
          <h1>Your resume, ready.</h1>
          <p className="subhead">
            Upload a PDF or DOCX and keep each version in your history.
          </p>
        </div>
        <button className="primary" onClick={() => setModal("upload")}>
          <Upload size={16} /> Upload resume
        </button>
      </div>
      <div className="resume-layout">
        <div className="panel resume-preview">
          <div className="preview-top">
            <div>
              <h2>{current ? current.originalName : "Your resume preview"}</h2>
              <p>
                {current
                  ? `${current.contentType === "application/pdf" ? "PDF" : "DOCX"} document · ${new Date(current.uploadedAt).toLocaleString()}`
                  : "Upload a PDF or DOCX file to see it here."}
              </p>
            </div>
            {current && (
              <a
                className="secondary resume-open-link"
                href={previewUrl || undefined}
                target="_blank"
                rel="noreferrer"
                download={current.originalName}
              >
                <ExternalLink size={15} /> Open original
              </a>
            )}
          </div>
          {!current ? (
            <div className="resume-empty">
              <FileUp size={26} />
              <b>No resume uploaded yet</b>
              <span>
                Your uploaded resume and its versions will appear here.
              </span>
              <button className="primary" onClick={() => setModal("upload")}>
                Upload resume
              </button>
            </div>
          ) : loading ? (
            <div className="resume-empty">Loading resume preview…</div>
          ) : previewError ? (
            <div className="resume-empty">{previewError}</div>
          ) : current.contentType === "application/pdf" ? (
            <iframe
              className="resume-pdf-viewer"
              src={previewUrl}
              title={`Preview ${current.originalName}`}
            />
          ) : (
            <div className="docx-preview">
              <div className="docx-preview-title">DOCX preview</div>
              {docxText ? (
                <pre>{docxText}</pre>
              ) : (
                <span>No readable text was found in this document.</span>
              )}
            </div>
          )}
        </div>
        <div className="resume-side">
          {current && (
            <div className="panel score-panel">
              <h2>Resume score</h2>
              <div className="score-big">
                <div className="score-ring xl"><span>86</span></div>
                <div>
                  <b>Looking good</b>
                  <small>A few tweaks could make it even stronger.</small>
                </div>
              </div>
            </div>
          )}
          <div className="panel resume-history">
            <div className="section-head">
              <div>
                <h2>Resume history</h2>
                <p>
                  {resumes.length}{" "}
                  {resumes.length === 1 ? "version" : "versions"} saved
                </p>
              </div>
              <Clock3 size={17} />
            </div>
            {resumes.length === 0 ? (
              <div className="history-empty">
                Uploaded versions will be listed here.
              </div>
            ) : (
              <div className="history-list">
                {resumes.map((resume, index) => (
                  <button
                    key={resume.id}
                    className={`history-item ${current?.id === resume.id ? "selected" : ""}`}
                    onClick={() => setSelectedId(resume.id)}
                  >
                    <span className="history-file">
                      <FileText size={16} />
                    </span>
                    <span className="history-copy">
                      <b>{resume.originalName}</b>
                      <small>
                        {new Date(resume.uploadedAt).toLocaleString()} ·{" "}
                        {formatBytes(resume.sizeBytes)}
                      </small>
                    </span>
                    {index === 0 && <em>Current</em>}
                  </button>
                ))}
              </div>
            )}
          </div>
          <div className="tip-card">
            <FileText size={16} />
            <div>
              <b>Private by default</b>
              <p>
                Your resume files and history are only available to your
                signed-in account.
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
function formatBytes(size) {
  if (size < 1024) return `${size} B`;
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(0)} KB`;
  return `${(size / (1024 * 1024)).toFixed(1)} MB`;
}
