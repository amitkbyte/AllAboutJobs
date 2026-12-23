import { apiUrl } from "../shared/config/env.js";
import {
  LayoutDashboard,
  BriefcaseBusiness,
  Sparkles,
  FileText,
  BarChart3,
  Settings,
  Search,
  Bell,
  ChevronDown,
  Menu,
  CircleHelp,
  LogOut,
  Target,
  CheckCircle2,
} from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { toUiApplication } from "../shared/utils/toUiApplication.js";
import Welcome from "../features/welcome/Welcome.jsx";
import Overview from "../features/overview/Overview.jsx";
import Discover from "../features/discovery/Discover.jsx";
import Applications from "../features/applications/Applications.jsx";
import Resume from "../features/resume/Resume.jsx";
import ATSMatch from "../features/ats/ATSMatch.jsx";
import Insights from "../features/insights/Insights.jsx";
import SettingsPage from "../features/settings/SettingsPage.jsx";
import Modal from "../shared/components/Modal.jsx";

export default function App() {
  const [page, setPage] = useState("Welcome"),
    [user, setUser] = useState(null),
    [token, setToken] = useState(() =>
      sessionStorage.getItem("clean-feed-access-token"),
    ),
    [jobs, setJobs] = useState([]),
    [emailLeads, setEmailLeads] = useState([]),
    [recentActivity, setRecentActivity] = useState([]),
    [resumeVersions, setResumeVersions] = useState([]),
    [filter, setFilter] = useState("All applications"),
    [query, setQuery] = useState(""),
    [modal, setModal] = useState(""),
    [selectedApplication, setSelectedApplication] = useState(null),
    [toast, setToast] = useState(""),
    [mobile, setMobile] = useState(false),
    [email, setEmail] = useState("alex.morgan@email.com");
  const notify = (s) => {
    setToast(s);
    setTimeout(() => setToast(""), 2600);
  };
  useEffect(() => {
    if (!token) {
      setJobs([]);
      setEmailLeads([]);
      setRecentActivity([]);
      return;
    }
    let active = true;
    const headers = { Authorization: `Bearer ${token}` };
    Promise.all([
      fetch(apiUrl("/api/auth/me"), { headers }),
      fetch(apiUrl("/api/applications"), { headers }),
      fetch(apiUrl("/api/applications/activity"), { headers }),
      fetch(apiUrl("/api/gmail/discovered"), { headers }),
    ])
      .then(async ([meResponse, appsResponse, activityResponse, leadsResponse]) => {
        if (meResponse.status === 401 || appsResponse.status === 401 || activityResponse.status === 401 || leadsResponse.status === 401) {
          sessionStorage.removeItem("clean-feed-access-token");
          if (active) {
            setToken(null);
            setUser(null);
            setPage("Welcome");
          }
          return;
        }
        if (!meResponse.ok || !appsResponse.ok || !activityResponse.ok || !leadsResponse.ok)
          throw new Error("Unable to load account data");
        const [me, apps, activity, leads] = await Promise.all([
          meResponse.json(),
          appsResponse.json(),
          activityResponse.json(),
          leadsResponse.json(),
        ]);
        if (active) {
          setUser(me.user);
          setJobs(apps.map(toUiApplication));
          setRecentActivity(activity);
          setEmailLeads(leads);
          const gmailResult = new URLSearchParams(window.location.search).get("gmail");
          setPage(gmailResult ? "Settings" : "Overview");
          if (gmailResult) {
            notify(gmailResult === "connected" ? "Gmail connected" : "Gmail connection was not completed");
            window.history.replaceState({}, "", window.location.pathname);
          }
        }
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [token]);
  useEffect(() => {
    if (!token) {
      setResumeVersions([]);
      return;
    }
    let active = true;
    fetch(apiUrl("/api/resumes"), {
      headers: { Authorization: `Bearer ${token}` },
    })
      .then(async (response) => {
        if (!response.ok) throw new Error();
        const data = await response.json();
        if (active) setResumeVersions(data);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [token]);
  const signOut = async () => {
    let revoked = false;
    try {
      const response = await fetch(apiUrl("/api/auth/logout"), {
        method: "POST",
        headers: { Authorization: `Bearer ${token}` },
      });
      revoked = response.ok;
    } catch {
    } finally {
      sessionStorage.removeItem("clean-feed-access-token");
      setToken(null);
      setUser(null);
      setJobs([]);
      setPage("Welcome");
      setMobile(false);
      notify(
        revoked
          ? "You’re signed out"
          : "Signed out here; server revocation could not be confirmed",
      );
    }
  };
  const saveProfile = async (profile) => {
    try {
      const response = await fetch(apiUrl("/api/auth/me"), {
        method: "PUT",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(profile),
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(data.message || "Could not save profile");
      sessionStorage.setItem("clean-feed-access-token", data.accessToken);
      setToken(data.accessToken);
      setUser(data.user);
      setEmail(data.user.email);
      return data.user;
    } catch (error) {
      notify(error.message || "Could not save profile");
      return null;
    }
  };
  const refreshActivity = async () => {
    if (!token) return;
    try {
      const response = await fetch(apiUrl("/api/applications/activity"), {
        headers: { Authorization: `Bearer ${token}` },
      });
      if (response.ok) setRecentActivity(await response.json());
    } catch {}
  };
  const refreshApplicationsAndActivity = async () => {
    if (!token) return;
    const headers = { Authorization: `Bearer ${token}` };
    try {
      const [applicationsResponse, activityResponse, leadsResponse] = await Promise.all([
        fetch(apiUrl("/api/applications"), { headers }),
        fetch(apiUrl("/api/applications/activity"), { headers }),
        fetch(apiUrl("/api/gmail/discovered"), { headers }),
      ]);
      if (!applicationsResponse.ok || !activityResponse.ok || !leadsResponse.ok) return;
      const [applicationsData, activityData, leadsData] = await Promise.all([
        applicationsResponse.json(), activityResponse.json(), leadsResponse.json(),
      ]);
      setJobs(applicationsData.map(toUiApplication));
      setRecentActivity(activityData);
      setEmailLeads(leadsData);
    } catch {}
  };
  const filtered = useMemo(
    () =>
      jobs.filter(
        (j) =>
          (filter === "All applications" ||
            (filter === "In progress"
              ? ["Applied", "Interview"].includes(j.status)
              : filter === "Interviews"
                ? j.status === "Interview"
                : j.status === "Offer")) &&
          `${j.role} ${j.company}`.toLowerCase().includes(query.toLowerCase()),
      ),
    [jobs, filter, query],
  );
  const saveApplication = async (j) => {
    const payload = {
      company: j.company,
      role: j.role,
      jobType: j.type || j.jobType || "Full-time",
      location: j.location || "Remote",
      sourceUrl: j.sourceUrl || j.url || null,
      status: j.status || "Applied",
      matchScore: j.match ?? j.matchScore ?? 80,
      notes: j.notes || null,
    };
    try {
      const response = await fetch(apiUrl("/api/applications"), {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(payload),
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok)
        throw new Error(data.message || "Could not save this application");
      setJobs((current) => [toUiApplication(data), ...current]);
      await refreshApplicationsAndActivity();
      setModal("");
      notify(`${data.company} added to your tracker`);
    } catch (error) {
      notify(error.message || "Could not save this application");
    }
  };
  const addSuggestion = (s) => {
    if (jobs.some((j) => j.company === s.company && j.role === s.role)) {
      notify("Already in your tracker");
      return;
    }
    saveApplication({ ...s, status: "Saved" });
  };
  const updateApplicationStatus = async (id, status) => {
    try {
      const response = await fetch(apiUrl(`/api/applications/${id}/status`), {
        method: "PATCH",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({ status }),
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok)
        throw new Error(data.message || "Could not update status");
      setJobs((current) =>
        current.map((job) => (job.id === id ? toUiApplication(data) : job)),
      );
      await refreshActivity();
    } catch (error) {
      notify(error.message || "Could not update status");
    }
  };
  const updateApplication = async (id, j) => {
    const payload = {
      company: j.company,
      role: j.role,
      jobType: j.jobType || j.type || "Full-time",
      location: j.location || "Not specified",
      sourceUrl: j.sourceUrl || j.url || null,
      status: j.status || "Applied",
      matchScore: Number(j.matchScore ?? j.match ?? 80),
      notes: j.notes || null,
    };
    try {
      const response = await fetch(apiUrl(`/api/applications/${id}`), {
        method: "PUT",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify(payload),
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok)
        throw new Error(data.message || "Could not update application");
      const updated = toUiApplication(data);
      setJobs((current) =>
        current.map((job) => (job.id === id ? updated : job)),
      );
      await refreshActivity();
      setModal("");
      setSelectedApplication(updated);
      notify("Application updated");
    } catch (error) {
      notify(error.message || "Could not update application");
    }
  };
  const deleteApplication = async (id) => {
    try {
      const response = await fetch(apiUrl(`/api/applications/${id}`), {
        method: "DELETE",
        headers: { Authorization: `Bearer ${token}` },
      });
      if (!response.ok) throw new Error("Could not delete application");
      setJobs((current) => current.filter((job) => job.id !== id));
      await refreshActivity();
      setModal("");
      setSelectedApplication(null);
      notify("Application deleted");
    } catch (error) {
      notify(error.message || "Could not delete application");
    }
  };
  const uploadResume = async (file) => {
    const body = new FormData();
    body.append("file", file);
    try {
      const response = await fetch(apiUrl("/api/resumes"), {
        method: "POST",
        headers: { Authorization: `Bearer ${token}` },
        body,
      });
      const data = await response.json().catch(() => ({}));
      if (!response.ok)
        throw new Error(data.message || "Could not upload resume");
      setResumeVersions((current) => [data, ...current]);
      setModal("");
      notify("Resume uploaded and added to version history");
    } catch (error) {
      notify(error.message || "Could not upload resume");
    }
  };
  const openApplication = (application, action = "details") => {
    setSelectedApplication(application);
    setModal(action);
  };
  const nav = [
    ["Overview", LayoutDashboard],
    ["Applications", BriefcaseBusiness],
    ["Discover jobs", Sparkles],
    ["My resume", FileText],
    ["ATS match", Target],
    ["Insights", BarChart3],
  ];
  return (
    <div className="app-shell">
      <aside className={`sidebar ${mobile ? "show" : ""}`}>
        <div className="brand">
          <div className="brand-mark">
            <span />
          </div>
          <span>clean feed</span>
        </div>
        <div className="nav-label">WORKSPACE</div>
        <nav>
          {nav.map(([name, Icon]) => (
            <button
              key={name}
              className={`nav-item ${page === name ? "active" : ""}`}
              onClick={() => {
                if (user) setPage(name);
                else setModal("signup");
                setMobile(false);
              }}
            >
              <Icon size={18} />
              <span>{name}</span>
              {user && name === "Applications" && (
                <em>
                  {
                    jobs.filter((j) =>
                      ["Applied", "Interview"].includes(j.status),
                    ).length
                  }
                </em>
              )}
              {name === "Discover jobs" && <i className="new-dot" />}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <button
            className="nav-item"
            onClick={() => (user ? setPage("Settings") : setModal("signup"))}
          >
            <Settings size={18} />
            Settings
          </button>
          <button
            className="nav-item help"
            onClick={() => notify("Help center is coming soon")}
          >
            <CircleHelp size={18} />
            Help & support
          </button>
          <div className="profile">
            {user ? (
              <>
                <div className="avatar">
                  {user.fullName
                    .split(/\s+/)
                    .map((part) => part[0])
                    .slice(0, 2)
                    .join("")
                    .toUpperCase()}
                </div>
                <div className="profile-text">
                  <b>{user.fullName}</b>
                  <small>Personal account</small>
                </div>
                <button
                  type="button"
                  className="profile-logout"
                  onClick={signOut}
                  aria-label="Sign out"
                >
                  <LogOut size={16} />
                </button>
              </>
            ) : (
              <button className="nav-item" onClick={() => setModal("login")}>
                <LogOut size={17} />
                Log in to your account
              </button>
            )}
          </div>
        </div>
      </aside>
      <main className="main">
        <header className="topbar">
          <button className="mobile-toggle" onClick={() => setMobile(!mobile)}>
            <Menu size={20} />
          </button>
          <div className="crumb">
            Workspace <span>/</span> <b>{page}</b>
          </div>
          <div className="top-actions">
            {user ? (
              <>
                <button
                  className="icon-button"
                  aria-label="Search"
                  onClick={() =>
                    document.querySelector(".search-input")?.focus()
                  }
                >
                  <Search size={18} />
                </button>
                <button
                  className="icon-button notification"
                  aria-label="Notifications"
                  onClick={() => notify("You’re all caught up")}
                >
                  <Bell size={18} />
                  <i />
                </button>
                <div className="top-avatar">
                  {user.fullName
                    .split(/\s+/)
                    .map((part) => part[0])
                    .slice(0, 2)
                    .join("")
                    .toUpperCase()}
                </div>
                <ChevronDown size={14} className="down" />
              </>
            ) : (
              <button
                className="welcome-login"
                onClick={() => setModal("login")}
              >
                Log in
              </button>
            )}
          </div>
        </header>
        {page === "Welcome" ? (
          <Welcome setPage={setPage} setModal={setModal} />
        ) : page === "Overview" ? (
          <Overview
            name={user?.fullName}
            jobs={jobs}
            recentActivity={recentActivity}
            filtered={filtered}
            filter={filter}
            setFilter={setFilter}
            query={query}
            setQuery={setQuery}
            setPage={setPage}
            setModal={setModal}
            notify={notify}
            openApplication={openApplication}
          />
        ) : page === "Discover jobs" ? (
          <Discover emailLeads={emailLeads} user={user} token={token} onAdd={addSuggestion} setModal={setModal} />
        ) : page === "Applications" ? (
          <Applications
            jobs={jobs}
            query={query}
            setQuery={setQuery}
            setModal={setModal}
            updateStatus={updateApplicationStatus}
            openApplication={openApplication}
          />
        ) : page === "My resume" ? (
          <Resume
            resumes={resumeVersions}
            token={token}
            setModal={setModal}
            notify={notify}
          />
        ) : page === "ATS match" ? (
          <ATSMatch
            setModal={setModal}
            token={token}
            resumes={resumeVersions}
          />
        ) : page === "Insights" ? (
          <Insights jobs={jobs} />
        ) : (
          <SettingsPage
            user={user}
            token={token}
            onGmailSynced={refreshApplicationsAndActivity}
            saveProfile={saveProfile}
            notify={notify}
            signOut={signOut}
          />
        )}
      </main>
      {modal && (
        <Modal
          kind={modal}
          application={selectedApplication}
          hideEdit={modal === "overview-details"}
          setKind={setModal}
          close={() => setModal("")}
          onAuth={(data) => {
            sessionStorage.setItem("clean-feed-access-token", data.accessToken);
            setToken(data.accessToken);
            setUser(data.user);
            setEmail(data.user.email);
            setPage("Overview");
          }}
          add={saveApplication}
          update={updateApplication}
          remove={deleteApplication}
          upload={uploadResume}
          notify={notify}
        />
      )}
      {toast && (
        <div className="toast">
          <CheckCircle2 size={17} />
          {toast}
        </div>
      )}
    </div>
  );
}
