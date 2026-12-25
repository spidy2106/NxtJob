import React, { useEffect, useState } from "react";
import { Mail, RefreshCw } from "lucide-react";
import { api } from "./api";

const messages = {
  unlinked:
    "Sign in with your password first, then link Google from the Gmail menu.",
  expired: "This request expired. Please try again.",
  cancelled: "Google authorization was cancelled.",
  linked: "Google sign-in is linked. Gmail access is still off.",
  connected: "Gmail connected.",
  denied: "Read access was not granted.",
  taken: "This Google account is already linked.",
  "wrong-account": "Choose the Google address you linked to NxtJob.",
  failed: "Connection failed. Check your Google configuration and try again.",
};
const outcome = new URL(location.href).searchParams.get("google");
export const notice = messages[outcome] || "";
if (outcome) history.replaceState(null, "", "/");
export async function start(action, fail) {
  try {
    const { url } = await api("/google/" + action, "POST");
    location.assign(url);
  } catch (e) {
    fail(
      e.status === 503
        ? "Google OAuth is not configured. Set the backend client credentials first."
        : e.message,
    );
  }
}
export function GoogleButton({ fail }) {
  return (
    <>
      <button
        className="google"
        type="button"
        onClick={() => start("login", fail)}
      >
        <img src="/0.svg" alt="" width="20" />
        Continue with Google
      </button>
      <div className="or">or sign in with email</div>
    </>
  );
}
export function Connections({ refresh }) {
  const [status, set] = useState(null),
    [message, say] = useState(notice),
    [busy, wait] = useState(false),
    [confirm, ask] = useState(false);
  useEffect(() => {
    api("/google/status")
      .then(set)
      .catch((e) => say(e.message));
  }, []);
  async function act(remove) {
    wait(true);
    say("");
    try {
      if (remove) {
        const result = await api("/google/link", "DELETE");
        ask(false);
        say(
          result.revoked
            ? "Disconnected and removed imported jobs."
            : "Disconnected locally. Remove any remaining access in your Google Account.",
        );
        set(await api("/google/status"));
      } else set(await api("/google/sync", "POST"));
      await refresh();
    } catch (e) {
      say(e.message);
    } finally {
      wait(false);
    }
  }
  return (
    <section className="connection">
      {message && <p role="status">{message}</p>}
      {status && (
        <>
          <div className="provider">
            <img src="/0.svg" width="25" alt="" />
            <div>
              <b>Google sign-in</b>
              <p>{status.account || "Not linked"}</p>
            </div>
          </div>
          {!status.enabled ? (
            <p>
              Set the Google client ID and secret on the server to enable
              sign-in.
            </p>
          ) : !status.account ? (
            <>
              <p>
                Link an account to sign in with Google. This step only shares
                your verified Google identity.
              </p>
              <button className="primary" onClick={() => start("link", say)}>
                Link Google account
              </button>
            </>
          ) : (
            <>
              <div className="provider">
                <Mail />
                <div>
                  <b>LinkedIn alerts</b>
                  <p>
                    {status.connected ? "Connected" : "Gmail access is off"}
                  </p>
                </div>
              </div>
              {status.connected ? (
                <>
                  <p>{status.message}</p>
                  {status.lastSync && (
                    <p>
                      Last sync · {new Date(status.lastSync).toLocaleString()}
                    </p>
                  )}
                  <button
                    disabled={busy}
                    className="primary"
                    onClick={() => act(false)}
                  >
                    <RefreshCw />
                    {busy ? "Working…" : "Sync now"}
                  </button>
                </>
              ) : (
                <>
                  <p>
                    Google grants read access to your whole mailbox. NxtJob
                    requests only recent LinkedIn alert emails in your inbox,
                    checks every five minutes by default and stores extracted
                    job details and message IDs.
                  </p>
                  <p>
                    Matches use local keyword scoring. No email content is sent
                    to OpenAI. You can disconnect and remove these imports at
                    any time.
                  </p>
                  {!status.ready ? (
                    <p>Set GOOGLE_TOKEN_KEY on the server first.</p>
                  ) : (
                    <button
                      className="primary"
                      onClick={() => start("gmail", say)}
                    >
                      Connect Gmail
                    </button>
                  )}
                </>
              )}
              {confirm ? (
                <>
                  <p>
                    Remove Google sign-in, Gmail access and all Gmail-imported
                    matches, including bookmarks? You can still sign in with
                    your password.
                  </p>
                  <div className="row">
                    <button onClick={() => ask(false)}>Cancel</button>
                    <button
                      className="secondary"
                      disabled={busy}
                      onClick={() => act(true)}
                    >
                      Remove connection
                    </button>
                  </div>
                </>
              ) : (
                <button
                  className="unlink"
                  disabled={busy}
                  onClick={() => ask(true)}
                >
                  Disconnect Google
                </button>
              )}
            </>
          )}
        </>
      )}
      <a
        href="https://myaccount.google.com/connections"
        target="_blank"
        rel="noreferrer"
      >
        Manage permissions at Google ↗
      </a>
    </section>
  );
}
