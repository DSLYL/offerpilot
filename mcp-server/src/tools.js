const API = process.env.OFFERPILOT_API || "http://localhost:8080/api";

async function get(path) {
  const r = await fetch(`${API}${path}`);
  if (!r.ok) throw new Error(`${r.status} ${r.statusText}`);
  return r.json();
}

async function post(path, data) {
  const r = await fetch(`${API}${path}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!r.ok) throw new Error(`${r.status} ${r.statusText}`);
  return r.json();
}

async function patch(path, data) {
  const r = await fetch(`${API}${path}`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!r.ok) throw new Error(`${r.status} ${r.statusText}`);
  return r.json();
}

// ── 看板 ──

export async function listApplications({ status, query } = {}) {
  let apps = await get("/applications");
  if (status) apps = apps.filter((a) => a.status === status);
  if (query) {
    const q = query.toLowerCase();
    apps = apps.filter(
      (a) =>
        (a.company || "").toLowerCase().includes(q) ||
        (a.title || "").toLowerCase().includes(q) ||
        ((a.city || "").toLowerCase().includes(q))
    );
  }
  return apps;
}

export async function getApplication({ application_id }) {
  return get(`/applications/${application_id}`);
}

export async function addApplication({
  company, title, jd_text,
  city = "", job_type = "", priority = "MEDIUM",
  deadline = "", source_url = "", status = "SAVED",
}) {
  return post("/applications", {
    company, title,
    jdText: jd_text,
    city, jobType: job_type,
    priority, deadline,
    sourceUrl: source_url,
    status,
  });
}

export async function editApplication({
  application_id,
  company,
  title,
  jd_text,
  city,
  job_type,
  priority,
  deadline,
  source_url,
  status,
}) {
  const body = {};
  if (company !== undefined) body.company = company;
  if (title !== undefined) body.title = title;
  if (jd_text !== undefined) body.jdText = jd_text;
  if (city !== undefined) body.city = city;
  if (job_type !== undefined) body.jobType = job_type;
  if (priority !== undefined) body.priority = priority;
  if (deadline !== undefined) body.deadline = deadline;
  if (source_url !== undefined) body.sourceUrl = source_url;
  if (status !== undefined) body.status = status;
  return patch(`/applications/${application_id}`, body);
}

export async function updateStatus({ application_id, new_status }) {
  return patch(`/applications/${application_id}/status`, {
    status: new_status,
    note: "MCP 更新状态",
  });
}

export async function getDashboard() {
  return get("/dashboard/stats");
}

// ── 信号 ──

export async function ingestSignal({
  content, source_type = "MANUAL",
  subject = "", sender = "", application_id = 0,
}) {
  const body = { content, sourceType: source_type };
  if (subject) body.subject = subject;
  if (sender) body.sender = sender;
  if (application_id) body.applicationId = application_id;
  return post("/status-signals/ingest", body);
}

export async function listSignals({ limit = 10 } = {}) {
  const r = await get("/status-signals/stats");
  return (r.recentSignals || []).slice(0, limit);
}
