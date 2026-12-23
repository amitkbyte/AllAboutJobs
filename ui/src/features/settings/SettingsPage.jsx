import { useEffect, useState } from "react";
import { Mail, LogOut, RefreshCw, Link2 } from "lucide-react";
import { apiUrl } from "../../shared/config/env.js";

const emptyProfile = {
  fullName: "",
  email: "",
  location: "",
  preferredRoles: "",
  preferredCompanies: "",
  workPreference: "Remote or hybrid",
  experienceLevel: "Senior",
};

export default function SettingsPage({ user, token, saveProfile, notify, signOut, onGmailSynced }) {
  const [profile, setProfile] = useState(emptyProfile);
  const [saving, setSaving] = useState(false);
  const [gmailConnected, setGmailConnected] = useState(false);
  const [gmailBusy, setGmailBusy] = useState(false);

  useEffect(() => {
    if (!token) return;
    fetch(apiUrl("/api/gmail/status"), { headers: { Authorization: `Bearer ${token}` } })
      .then((response) => response.ok ? response.json() : null)
      .then((data) => { if (data) setGmailConnected(data.connected); })
      .catch(() => {});
  }, [token]);

  useEffect(() => {
    setProfile({
      fullName: user?.fullName || "",
      email: user?.email || "",
      location: user?.location || "",
      preferredRoles: user?.preferredRoles || "",
      preferredCompanies: user?.preferredCompanies || "",
      workPreference: user?.workPreference || "Remote or hybrid",
      experienceLevel: user?.experienceLevel || "Senior",
    });
  }, [user]);

  const setField = (field) => (event) =>
    setProfile((current) => ({ ...current, [field]: event.target.value }));

  const submit = async (event) => {
    event.preventDefault();
    setSaving(true);
    try {
      const saved = await saveProfile(profile);
      if (saved) notify("Profile and preferences saved");
    } finally {
      setSaving(false);
    }
  };

  const connectGmail = async () => {
    setGmailBusy(true);
    try {
      const response = await fetch(apiUrl("/api/gmail/connect"), {
        headers: { Authorization: `Bearer ${token}` },
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(data.message || "Could not start Gmail connection");
      window.location.assign(data.authorizationUrl);
    } catch (error) {
      notify(error.message || "Could not connect Gmail");
      setGmailBusy(false);
    }
  };

  const syncGmail = async () => {
    setGmailBusy(true);
    try {
      const response = await fetch(apiUrl("/api/gmail/sync"), {
        method: "POST",
        headers: { Authorization: `Bearer ${token}` },
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(data.message || "Gmail sync failed");
      await onGmailSynced?.();
      const parts = [];
      if (data.updatedApplications) parts.push(`${data.updatedApplications} application${data.updatedApplications === 1 ? "" : "s"} updated`);
      if (data.discoveredLeads) parts.push(`${data.discoveredLeads} job lead${data.discoveredLeads === 1 ? "" : "s"} found`);
      notify(parts.length ? `Gmail sync: ${parts.join(" · ")}` : "Gmail sync found no new job leads or status updates");
    } catch (error) {
      notify(error.message || "Gmail sync failed");
    } finally {
      setGmailBusy(false);
    }
  };

  const disconnectGmail = async () => {
    setGmailBusy(true);
    try {
      const response = await fetch(apiUrl("/api/gmail/connection"), {
        method: "DELETE",
        headers: { Authorization: `Bearer ${token}` },
      });
      if (!response.ok) throw new Error("Could not disconnect Gmail");
      setGmailConnected(false);
      notify("Gmail disconnected");
    } catch (error) {
      notify(error.message || "Could not disconnect Gmail");
    } finally {
      setGmailBusy(false);
    }
  };

  return (
    <div className="content">
      <div className="welcome-row">
        <div>
          <div className="eyebrow">MAKE IT YOURS</div>
          <h1>Settings</h1>
          <p className="subhead">Manage your account and job search preferences.</p>
        </div>
      </div>
      <form onSubmit={submit}>
        <div className="settings-grid">
          <div className="panel settings-panel">
            <h2>Profile</h2>
            <p>How employers and Clean Feed can reach you.</p>
            <label>
              Full name
              <input value={profile.fullName} onChange={setField("fullName")} maxLength={120} required />
            </label>
            <label>
              Email address
              <input type="email" value={profile.email} onChange={setField("email")} maxLength={254} required />
            </label>
            <label>
              Location
              <input value={profile.location} onChange={setField("location")} maxLength={180} placeholder="City, region" />
            </label>
          </div>
          <div className="panel settings-panel">
            <h2>Job preferences</h2>
            <p>Help us find roles that feel right.</p>
            <label>
              Roles you’re looking for
              <input value={profile.preferredRoles} onChange={setField("preferredRoles")} maxLength={500} placeholder="Product Designer, UX Designer" />
            </label>
            <label>
              Company career boards to watch
              <textarea value={profile.preferredCompanies} onChange={setField("preferredCompanies")} maxLength={1200} rows={3} placeholder="https://boards.greenhouse.io/acme, https://jobs.lever.co/example, https://careers.smartrecruiters.com/company, https://jobs.ashbyhq.com/company" />
              <small>Paste public Greenhouse, Lever, SmartRecruiters, or Ashby board URLs, separated by commas.</small>
            </label>
            <label>
              Work preference
              <select value={profile.workPreference} onChange={setField("workPreference")}>
                <option>Remote or hybrid</option>
                <option>Remote</option>
                <option>Hybrid</option>
                <option>On-site</option>
              </select>
            </label>
            <label>
              Experience level
              <select value={profile.experienceLevel} onChange={setField("experienceLevel")}>
                <option>Mid-level</option>
                <option>Senior</option>
                <option>Lead</option>
                <option>Entry-level</option>
              </select>
            </label>
          </div>
        </div>
        <button className="primary" type="submit" disabled={saving}>
          {saving ? "Saving…" : "Save profile and preferences"}
        </button>
      </form>
      <div className="panel email-panel gmail-panel">
        <div className="timeline-icon purple"><Mail size={14} /></div>
        <div className="gmail-copy">
          <h3>Gmail application updates</h3>
          <p>Check application emails and sync detected Applied, Interview, Offer, or Rejected statuses to tracked jobs. Access is read-only.</p>
          <small>{gmailConnected ? "Gmail is connected" : "Gmail is not connected"}</small>
        </div>
        {gmailConnected ? (
          <div className="gmail-actions">
            <button className="primary" disabled={gmailBusy} onClick={syncGmail}><RefreshCw size={14} /> {gmailBusy ? "Working…" : "Sync email"}</button>
            <button className="secondary" disabled={gmailBusy} onClick={disconnectGmail}>Disconnect</button>
          </div>
        ) : (
          <button className="secondary" disabled={gmailBusy} onClick={connectGmail}><Link2 size={14} /> {gmailBusy ? "Connecting…" : "Connect Gmail"}</button>
        )}
      </div>
      <div className="panel email-panel">
        <div className="timeline-icon purple"><Mail size={14} /></div>
        <div>
          <h3>Email updates</h3>
          <p>Get a heads-up when application statuses change and new jobs match your profile.</p>
        </div>
        <button className="toggle on" onClick={(e) => {
          e.currentTarget.classList.toggle("on");
          notify("Email preferences updated");
        }}><i /></button>
      </div>
      <div className="panel email-panel">
        <div className="timeline-icon orange-t"><LogOut size={14} /></div>
        <div>
          <h3>Sign out</h3>
          <p>Sign out of this account on this device.</p>
        </div>
        <button className="secondary" onClick={signOut}>Sign out</button>
      </div>
    </div>
  );
}
