# OfferPilot MCP Skill

Use OfferPilot when a user asks about campus recruiting applications, interview progress, status updates, dashboard summaries, or importing recruiting email and SMS signals.

## Tools

| Tool | Purpose |
|------|---------|
| `list_applications` | List applications, optionally filtered by status or keyword. |
| `get_application` | Get one application's details, timeline, and signals. |
| `add_application` | Add a new job application; pass `status` to place it directly in a stage. |
| `edit_application` | Edit an existing application, including manual stage changes. |
| `update_status` | Move an application to a new status. |
| `get_dashboard` | Get dashboard statistics and funnel data. |
| `ingest_signal` | Import email, SMS, webhook, or manual text and parse status changes. |
| `list_signals` | List recent recruiting signals. |

## Status Values

`SAVED`, `PREPARING`, `APPLIED`, `WRITTEN_TEST`, `FIRST_INTERVIEW`, `SECOND_INTERVIEW`, `HR_INTERVIEW`, `OFFER`, `REJECTED`, `WITHDRAWN`

Use `WRITTEN_TEST`, `FIRST_INTERVIEW`, or `SECOND_INTERVIEW` when the user says the job is already in written test, first interview, or second interview.
