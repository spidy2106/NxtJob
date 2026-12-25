// Use one origin for the React application and Spring's session cookie.
export async function api(path, method = "GET", data) {
  const options = {
    method,
    credentials: "same-origin",
    cache: "no-store",
    headers: { Accept: "application/json" },
  };
  if (method !== "GET") {
    const { token } = await api("/csrf");
    options.headers["X-CSRF-TOKEN"] = token;
    if (data instanceof URLSearchParams) options.body = data;
    else if (data) {
      options.headers["Content-Type"] = "application/json";
      options.body = JSON.stringify(data);
    }
  }
  const res = await fetch("/api" + path, options);
  if (!res.ok) {
    const messages = {
      400: "Check your details. Passwords must be 12–72 bytes.",
      401:
        path === "/login"
          ? "The email or password is incorrect."
          : "Sign in to continue.",
      403:
        path === "/register"
          ? "Check your invite code."
          : "Your session expired. Please sign in again.",
      409: "This account already exists. Sign in instead.",
    };
    if (
      [401, 403].includes(res.status) &&
      !["/login", "/register"].includes(path)
    )
      window.dispatchEvent(new Event("expired"));
    throw Object.assign(
      new Error(
        messages[res.status] || "The server could not complete this request.",
      ),
      { status: res.status },
    );
  }
  if (res.status === 204 || res.status === 201) return;
  if (!res.headers.get("content-type")?.includes("application/json"))
    throw Error("Check your Spring Boot API connection.");
  return res.json();
}
