// Quick test: send MCP list_tools request and verify response
import { spawn } from "child_process";

const child = spawn("node", ["bin/offerpilot-mcp.js"], {
  stdio: ["pipe", "pipe", "pipe"],
});

const outputs = [];

child.stdout.on("data", (d) => outputs.push(d.toString()));

// Send list_tools request
const request = JSON.stringify({
  jsonrpc: "2.0",
  id: 1,
  method: "tools/list",
  params: {},
});
child.stdin.write(request + "\n");

// Wait and collect response
setTimeout(() => {
  child.kill();
  const output = outputs.join("");
  try {
    // Find JSON response lines
    const lines = output.split("\n").filter((l) => l.trim());
    const lastLine = lines[lines.length - 1];
    const resp = JSON.parse(lastLine);
    if (resp.result && resp.result.tools) {
      console.log(`✓ MCP protocol OK — ${resp.result.tools.length} tools registered`);
      resp.result.tools.forEach((t) => console.log(`  - ${t.name}`));
      process.exit(0);
    } else {
      console.log("✗ Unexpected response:", lastLine);
      process.exit(1);
    }
  } catch (e) {
    console.log("✗ Parse error:", e.message);
    console.log("Raw:", output.substring(0, 500));
    process.exit(1);
  }
}, 2000);
