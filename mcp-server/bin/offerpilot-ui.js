#!/usr/bin/env node
import { startUI, initProject } from "../src/serve.js";

const cmd = process.argv[2] || "ui";
const cwd = process.cwd();

if (cmd === "init") {
  const target = process.argv[3] || "offerpilot";
  await initProject({ targetDir: target });
} else if (cmd === "ui" || cmd === "start") {
  await startUI({ projectRoot: cwd, openBrowser: true });
} else {
  console.log(`OfferPilot CLI

Usage:
  offerpilot ui       Start everything and open browser
  offerpilot init     Create a new project

Examples:
  npx offerpilot-mcp ui          # Start the web UI in current project
  npx offerpilot-mcp init myapp  # Create new project in ./myapp
`);
  process.exit(1);
}
