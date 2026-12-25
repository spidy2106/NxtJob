import { GoogleButton, Connections, notice } from "./Google";
import React, { useState, useEffect, useRef } from "react";
import { createRoot } from "react-dom/client";
import {
  ArrowRight,
  ArrowUpDown,
  Bookmark,
  BriefcaseBusiness,
  ChevronDown,
  Eye,
  EyeOff,
  LayoutGrid,
  LockKeyhole,
  LogOut,
  Mail,
  MapPin,
  Search,
  ShieldCheck,
  SlidersHorizontal,
  Sparkles,
  X,
  RefreshCw,
} from "lucide-react";
import { api } from "./api";
import Landscape from "./Landscape";
import banner from "./banner.svg";
import "./style.css";

function Brand() {
  return (
    <div className="logo">
      <svg width="37" height="37" viewBox="0 0 40 40">
        <rect width="40" height="40" fill="#6846ed" rx="12" />
        <path
          d="M10 29V12L28 29V12M22 12H28V18"
          fill="none"
          stroke="white"
          strokeWidth="4"
          strokeLinejoin="round"
          strokeLinecap="round"
        />
      </svg>
      Nxt<span>Job</span>
    </div>
  );
}
function Auth({ enter, initialError }) {
  const [options, setOptions] = useState({});
  useEffect(() => {
    api("/options")
      .then(setOptions)
      .catch(() => fail("Unable to load sign-in options."));
  }, []);
  const [signup, setSignup] = useState(false),
    [visible, setVisible] = useState(false),
    [error, fail] = useState(initialError || notice),
    [busy, setBusy] = useState(false);
  async function submit(e) {
    e.preventDefault();
    const values = Object.fromEntries(new FormData(e.currentTarget));
    values.email = values.email.trim();
    fail("");
    setBusy(true);
    try {
      if (signup) await api("/register", "POST", values);
      await api(
        "/login",
        "POST",
        new URLSearchParams({ email: values.email, password: values.password }),
      );
      enter(await api("/me"));
    } catch (err) {
      fail(err.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <main className="auth">
      <section className="scene">
        <Landscape />
        <Brand />
        <div className="pitch">
          <h1>
            Find your next
            <br />
            great role.
          </h1>
          <p>Job matches ranked by your skills and preferences.</p>
        </div>
      </section>
      <section className="signin">
        <form onSubmit={submit}>
          <Brand />
          <h1>{signup ? "Create your account" : "Welcome back"}</h1>
          <p>
            {signup
              ? "Use your invitation to join NxtJob."
              : "Sign in to your NxtJob workspace."}
          </p>
          {!signup && options.google && <GoogleButton fail={fail} />}
          <label>
            Email address
            <div className="entry">
              <Mail />
              <input
                type="email"
                required
                name="email"
                placeholder="you@company.com"
                autoComplete="username"
              />
            </div>
          </label>
          <label>
            Password
            <div className="entry">
              <LockKeyhole />
              <input
                type={visible ? "text" : "password"}
                required
                minLength={signup ? 12 : 1}
                maxLength={72}
                name="password"
                autoComplete={signup ? "new-password" : "current-password"}
                placeholder={
                  signup ? "At least 12 characters" : "Enter your password"
                }
              />
              <button
                type="button"
                aria-label={visible ? "Hide password" : "Show password"}
                onClick={() => setVisible(!visible)}
              >
                {visible ? <EyeOff /> : <Eye />}
              </button>
            </div>
          </label>
          {signup && (
            <label>
              Invitation code
              <div className="entry">
                <ShieldCheck />
                <input
                  name="code"
                  required
                  placeholder="Enter your invite code"
                />
              </div>
            </label>
          )}
          {error && <p role="alert">{error}</p>}
          <button className="primary" disabled={busy}>
            {busy ? "Please wait…" : signup ? "Create account" : "Sign in"}{" "}
            <ArrowRight />
          </button>
          {options.registration && (
            <div className="swap">
              {signup ? "Already have an account?" : "New to NxtJob?"}{" "}
              <button
                type="button"
                disabled={busy}
                onClick={() => {
                  fail("");
                  setSignup(!signup);
                  setVisible(false);
                }}
              >
                {signup ? "Sign in" : "Create account"}
              </button>
            </div>
          )}
          <div className="secure">
            <ShieldCheck /> Secure sign-in
          </div>
        </form>
      </section>
    </main>
  );
}
function Modal({ title, close, children }) {
  const ref = useRef();
  useEffect(() => {
    ref.current.showModal();
  }, []);
  return (
    <dialog ref={ref} onCancel={close}>
      <div className="headline">
        <h2>{title}</h2>
        <button aria-label="Close" onClick={close}>
          <X />
        </button>
      </div>
      {children}
    </dialog>
  );
}
function Preferences({ prefs, update }) {
  const [error, fail] = useState("");
  async function submit(e) {
    e.preventDefault();
    const data = Object.fromEntries(new FormData(e.currentTarget));
    data.remoteOnly = !!data.remoteOnly;
    for (const key of ["minMatchScore", "maxAlertsPerDay"])
      data[key] = +data[key];
    try {
      update(await api("/preferences", "PUT", data));
    } catch (err) {
      fail(err.message);
    }
  }
  return (
    <form onSubmit={submit}>
      {[
        ["preferredRoles", "Preferred roles"],
        ["preferredLocations", "Locations"],
        ["techStack", "Skills"],
        ["minMatchScore", "Minimum alert score (%)"],
        ["maxAlertsPerDay", "Daily alert target"],
      ].map(([key, label], i) => (
        <label key={key}>
          {label}
          <input
            name={key}
            defaultValue={prefs[key]}
            type={i >= 3 ? "number" : "text"}
            required={i === 0 || i >= 3}
            maxLength={255}
            min={i === 4 ? 1 : 0}
            max={100}
          />
        </label>
      ))}
      <label>
        <input
          type="checkbox"
          name="remoteOnly"
          defaultChecked={prefs.remoteOnly}
        />{" "}
        Remote roles only
      </label>
      {error && <p role="alert">{error}</p>}
      <button className="primary">Save preferences</button>
    </form>
  );
}
function jobInfo(j) {
  const [city, mode] = (j.location || "Location unspecified").split(" · ");
  const parts = (j.description || "").split("\n");
  const tags =
    parts.length > 1 && parts[0].length < 65 && parts[0].includes(",")
      ? parts.shift().split(", ")
      : [];
  return { ...j, city, mode, tags, body: parts.join("\n") };
}
function JobCard({ j, toggle, open, detail }) {
  const logo = [
    "Google",
    "Microsoft",
    "Spotify",
    "Atlassian",
    "Amazon",
    "Uber",
  ].indexOf(j.company);
  const hours = Math.floor((Date.now() - Date.parse(j.matchedAt)) / 3600000);
  return (
    <>
      <div className="row">
        <div className="brand">
          {logo < 0 ? (
            j.company?.[0]
          ) : (
            <img width="28" alt="" src={"/" + logo + ".svg"} />
          )}
        </div>
        <div>
          <div className="company">{j.company}</div>
          <div className="age">
            {hours < 1
              ? "Just now"
              : hours < 24
                ? hours + "h ago"
                : Math.floor(hours / 24) + "d ago"}
          </div>
        </div>
        <button
          className={"mark " + (j.saved ? "marked" : "")}
          aria-label={(j.saved ? "Unsave " : "Save ") + j.title}
          aria-pressed={j.saved}
          onClick={() => toggle(j)}
        >
          <Bookmark />
        </button>
      </div>
      <h3>{j.title}</h3>
      <div className="location">
        <MapPin />
        {j.city}
        {j.mode && (
          <>
            <em />
            {j.mode}
          </>
        )}
      </div>
      <div className="tagset">
        {j.tags.map((t, i) => (
          <div key={i} className="tag">
            {t}
          </div>
        ))}
      </div>
      {detail && (
        <p className="description">
          {j.gmail && (
            <>
              Gmail import · Keyword score based on your preferences.
              <br />
            </>
          )}
          {j.gmail &&
          /^https:\/\/www\.linkedin\.com\/jobs\/view\/\d+\/$/.test(j.body) ? (
            <a target="_blank" rel="noreferrer" href={j.body}>
              View job on LinkedIn ↗
            </a>
          ) : (
            j.body || "No description was included in the alert."
          )}
        </p>
      )}
      <div className="foot">
        <div
          className="score"
          style={{
            "--pct": j.score + "%",
            color: j.score < 80 ? "#99600f" : undefined,
          }}
        >
          <div className="ring" />
          {j.score}% match
        </div>
        {!detail && (
          <button className="more" onClick={open}>
            View details <ArrowRight />
          </button>
        )}
      </div>
    </>
  );
}
const blank = { city: "", score: 0 };
function Dashboard({ user, leave }) {
  const [jobs, setJobs] = useState([]),
    [prefs, setPrefs] = useState(null),
    [loading, setLoading] = useState(true),
    [error, fail] = useState(""),
    [modal, show] = useState(notice ? "gmail" : ""),
    [saved, only] = useState(false),
    [query, search] = useState(""),
    [order, sort] = useState("Best match"),
    [filters, filter] = useState(blank);
  async function load() {
    setLoading(true);
    fail("");
    try {
      const [list, p] = await Promise.all([
        api("/matches"),
        api("/preferences"),
      ]);
      setJobs(list.map(jobInfo));
      setPrefs(p);
    } catch (e) {
      fail(e.message);
    } finally {
      setLoading(false);
    }
  }
  useEffect(() => {
    load();
  }, []);
  async function toggle(j) {
    try {
      const result = await api("/matches/" + j.id, "PUT", { saved: !j.saved });
      setJobs((xs) => xs.map((x) => (x.id === j.id ? { ...x, ...result } : x)));
    } catch (e) {
      show("");
      fail(e.message);
    }
  }
  const name = user.email.split("@")[0].split(/[._+-]/)[0];
  const close = () => show("");
  function page(x) {
    only(x);
    filter(blank);
    search("");
  }
  const list = jobs.filter(
    (j) =>
      (!saved || j.saved) &&
      (!filters.city || j.city === filters.city) &&
      j.score >= filters.score &&
      [j.title, j.company, j.location, j.description]
        .join(" ")
        .toLowerCase()
        .includes(query.trim().toLowerCase()),
  );
  if (order === "Best match") list.sort((a, b) => b.score - a.score);
  if (order === "Company")
    list.sort((a, b) => a.company.localeCompare(b.company));
  const detail = jobs.find((j) => j.id === modal);
  return (
    <>
      <header>
        <div className="wrap top">
          <Brand />
          <nav>
            <button className={!saved ? "on" : ""} onClick={() => page(false)}>
              <LayoutGrid />
              Dashboard
            </button>
            <button className={saved ? "on" : ""} onClick={() => page(true)}>
              <Bookmark />
              Saved jobs
            </button>
            <button onClick={() => show("prefs")} disabled={!prefs}>
              <SlidersHorizontal />
              Preferences
            </button>
          </nav>
          <div className="right">
            <button className="mailBtn" onClick={() => show("gmail")}>
              <Mail />
              Gmail
            </button>
            <button aria-label="Refresh jobs" onClick={load} disabled={loading}>
              <RefreshCw />
            </button>
            <button
              className="avatar"
              aria-label="Account"
              onClick={() => show("account")}
            >
              {name.slice(0, 1).toUpperCase()}
            </button>
          </div>
        </div>
      </header>
      <main className="wrap">
        <section id="hero">
          <img id="art" alt="" src={banner} />
          <div className="welcome">
            <h1>
              Welcome back,{" "}
              <span>{name[0].toUpperCase() + name.slice(1)}!</span>
            </h1>
            <p>Here’s how your job matches stack up.</p>
            <div className="metrics">
              {[
                [BriefcaseBusiness, jobs.length, "Job matches"],
                [
                  Sparkles,
                  jobs.filter((j) => j.score >= 90).length,
                  "90%+ matches",
                ],
                [Bookmark, jobs.filter((j) => j.saved).length, "Saved jobs"],
              ].map(([Icon, n, label]) => (
                <div className="metric" key={label}>
                  <i>
                    <Icon />
                  </i>
                  <b>{loading ? "–" : n}</b>
                  <small>{label}</small>
                </div>
              ))}
            </div>
          </div>
        </section>
        <div className="headline">
          <h2>{saved ? "Saved jobs" : "Job matches"}</h2>
          <div className="tools">
            <label className="search">
              <Search />
              <input
                value={query}
                onChange={(e) => search(e.target.value)}
                type="search"
                placeholder="Search jobs or companies"
                aria-label="Search jobs"
              />
            </label>
            <button className="control" onClick={() => show("filter")}>
              <SlidersHorizontal />
              Filters{filters.city || filters.score > 0 ? " •" : ""}
            </button>
            <label className="control sort">
              <ArrowUpDown />
              <select
                aria-label="Sort"
                value={order}
                onChange={(e) => sort(e.target.value)}
              >
                <option>Best match</option>
                <option>Newest</option>
                <option>Company</option>
              </select>
              <i>
                <ChevronDown />
              </i>
            </label>
          </div>
        </div>
        {error && <p role="alert">{error}</p>}
        <div id="grid">
          {list.map((j) => (
            <article key={j.id}>
              <JobCard j={j} toggle={toggle} open={() => show(j.id)} />
            </article>
          ))}
        </div>
        {!list.length && !error && (
          <div className="empty">
            {loading
              ? "Loading your matches…"
              : jobs.length
                ? "No matches in this view."
                : "Set your preferences to start receiving matches from new alerts."}
            {!loading && (
              <button
                className="secondary"
                onClick={() => (jobs.length ? page(false) : show("prefs"))}
              >
                {jobs.length ? "Show all jobs" : "Set preferences"}
              </button>
            )}
          </div>
        )}
      </main>
      {detail && (
        <Modal title="Job details" close={close}>
          <JobCard j={detail} toggle={toggle} detail />
        </Modal>
      )}
      {modal === "prefs" && prefs && (
        <Modal title="Preferences" close={close}>
          <Preferences
            prefs={prefs}
            update={(p) => {
              setPrefs(p);
              close();
            }}
          />
        </Modal>
      )}
      {modal === "gmail" && (
        <Modal title="Google & Gmail" close={close}>
          <Connections refresh={load} />
        </Modal>
      )}
      {modal === "account" && (
        <Modal title="Account" close={close}>
          <p>{user.email}</p>
          <p>{user.currentRole}</p>
          <button
            className="primary"
            onClick={async () => {
              try {
                await api("/logout", "POST");
                leave();
              } catch (e) {
                close();
                fail(e.message);
              }
            }}
          >
            <LogOut />
            Sign out
          </button>
        </Modal>
      )}
      {modal === "filter" && (
        <Modal title="Filter jobs" close={close}>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              filter(Object.fromEntries(new FormData(e.currentTarget)));
              close();
            }}
          >
            <label>
              Location
              <select name="city" defaultValue={filters.city}>
                <option value="">All locations</option>
                {[...new Set(jobs.map((j) => j.city))].map((x) => (
                  <option key={x}>{x}</option>
                ))}
              </select>
            </label>
            <label>
              Minimum match (%)
              <input
                name="score"
                type="number"
                min="0"
                max="100"
                required
                defaultValue={filters.score}
              />
            </label>
            <div className="row">
              <button
                className="secondary"
                type="button"
                onClick={() => {
                  filter(blank);
                  close();
                }}
              >
                Reset
              </button>
              <button className="primary">Apply filters</button>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
function App() {
  const [user, set] = useState(undefined),
    [error, fail] = useState("");
  useEffect(() => {
    const expire = () => {
      set(null);
      fail("");
    };
    window.addEventListener("expired", expire);
    api("/me")
      .then(set)
      .catch((e) => {
        if (e.status !== 401)
          fail("Unable to reach the backend. Check the server and retry.");
        set(null);
      });
    return () => window.removeEventListener("expired", expire);
  }, []);
  if (user === undefined)
    return <main className="empty">Opening your workspace…</main>;
  return user ? (
    <Dashboard
      user={user}
      leave={() => {
        set(null);
        fail("");
      }}
    />
  ) : (
    <Auth initialError={error} enter={set} />
  );
}
createRoot(document.getElementById("root")).render(<App />);
