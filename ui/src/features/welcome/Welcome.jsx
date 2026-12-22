import {
  BriefcaseBusiness,
  Sparkles,
  ArrowRight,
  Check,
  Target,
} from "lucide-react";

export default function Welcome({ setPage, setModal }) {
  return (
    <div className="welcome-page">
      <div className="welcome-hero">
        <div className="welcome-copy">
          <div className="eyebrow">
            <span className="pulse" /> A MORE THOUGHTFUL JOB SEARCH
          </div>
          <h1>
            Your next chapter
            <br />
            starts <em>with a plan.</em>
          </h1>
          <p>
            Bring your applications, resume, and next opportunity into one calm,
            clear space. Make your search feel a little more like you.
          </p>
          <div className="welcome-buttons">
            <button className="primary" onClick={() => setModal("signup")}>
              Get started <ArrowRight size={16} />
            </button>
            <button className="welcome-login" onClick={() => setModal("login")}>
              Log in
            </button>
          </div>
          <div className="welcome-proof">
            <div className="proof-avatars">
              <i>J</i>
              <i>M</i>
              <i>A</i>
            </div>
            <span>Made for your next move</span>
            <span className="proof-star">✦</span>
          </div>
        </div>
        <div className="welcome-art">
          <div className="welcome-orbit one" />
          <div className="welcome-orbit two" />
          <div className="welcome-spark">✳</div>
          <div className="welcome-floating float-match">
            <span>✦</span>
            <div>
              <b>Your skills, seen.</b>
              <small>94% resume match</small>
            </div>
          </div>
          <div className="welcome-floating float-update">
            <span className="update-check">
              <Check size={14} />
            </span>
            <div>
              <b>Figma got back to you</b>
              <small>Interview invitation · just now</small>
            </div>
          </div>
          <div className="welcome-paper">
            <div className="paper-mini-logo">AM</div>
            <b>Your resume</b>
            <small>READY FOR A NEW CHAPTER</small>
            <i />
            <i />
            <i />
          </div>
        </div>
      </div>
      <div className="welcome-features">
        <div>
          <span className="feature-symbol lavender">
            <BriefcaseBusiness size={16} />
          </span>
          <b>Stay in the loop</b>
          <p>See every application and update in one place.</p>
        </div>
        <div>
          <span className="feature-symbol peach">
            <Sparkles size={16} />
          </span>
          <b>Meet your match</b>
          <p>Discover roles picked for your experience.</p>
        </div>
        <div>
          <span className="feature-symbol green">
            <Target size={16} />
          </span>
          <b>Show up ready</b>
          <p>Fine tune your resume and feel prepared.</p>
        </div>
      </div>
      <footer className="welcome-footer">
        <span className="welcome-brand">
          <span className="brand-mark">
            <span />
          </span>{" "}
          clean feed
        </span>
        <span>Made for the work you want to do.</span>
        <button onClick={() => setModal("signup")}>
          Create your free account <ArrowRight size={13} />
        </button>
      </footer>
    </div>
  );
}
