import { useEffect, useState } from "react";
import { Mail, LogOut } from "lucide-react";

const emptyProfile = {
  fullName: "",
  email: "",
  location: "",
  preferredRoles: "",
  workPreference: "Remote or hybrid",
  experienceLevel: "Senior",
};

export default function SettingsPage({ user, saveProfile, notify, signOut }) {
  const [profile, setProfile] = useState(emptyProfile);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    setProfile({
      fullName: user?.fullName || "",
      email: user?.email || "",
      location: user?.location || "",
      preferredRoles: user?.preferredRoles || "",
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
