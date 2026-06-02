import { spawn, execFileSync } from "child_process";
import { existsSync } from "fs";
import http from "http";
import { resolve } from "path";

function run(cmd, args, opts = {}) {
  return new Promise((resolvePromise, reject) => {
    const child = spawn(cmd, args, {
      stdio: "inherit",
      ...opts,
    });
    child.on("close", (code) => {
      if (code === 0) resolvePromise();
      else reject(new Error(`${cmd} exited with ${code}`));
    });
  });
}

function sleep(ms) {
  return new Promise((r) => setTimeout(r, ms));
}

function canConnect(port) {
  return new Promise((resolveCheck) => {
    const req = http.get({ host: "localhost", port, path: "/", timeout: 1000 }, (res) => {
      res.resume();
      resolveCheck(true);
    });
    req.on("timeout", () => {
      req.destroy();
      resolveCheck(false);
    });
    req.on("error", () => resolveCheck(false));
  });
}

async function checkPort(port, maxRetries = 30) {
  for (let i = 0; i < maxRetries; i++) {
    if (await canConnect(port)) {
      return true;
    }
    await sleep(1000);
  }
  return false;
}

function openUrl(url) {
  const opener =
    process.platform === "darwin" ? "open" :
      process.platform === "win32" ? "cmd" :
        "xdg-open";
  const args = process.platform === "win32" ? ["/c", "start", "", url] : [url];
  execFileSync(opener, args, { stdio: "ignore" });
}

export async function startUI({ projectRoot, openBrowser = true }) {
  console.log("\n OfferPilot UI starting...\n");

  // 1. Backend (Java + H2 内嵌数据库，无需 Docker)
  const backendDir = resolve(projectRoot, "backend");
  if (existsSync(resolve(backendDir, "pom.xml"))) {
    console.log("▹ Starting Java backend...");
    const mvnw = process.platform === "win32" ? "mvnw.cmd" : "./mvnw";
    const backend = spawn(mvnw, ["spring-boot:run"], {
      cwd: backendDir,
      stdio: "pipe",
    });
    backend.stderr.on("data", (d) => {
      // Filter out Spring logs, keep only errors
      const txt = d.toString();
      if (txt.includes("ERROR") || txt.includes("Exception")) process.stderr.write(txt);
    });
    process.on("exit", () => backend.kill());
  }

  // Wait for backend
  console.log("  Waiting for backend (port 8080)...");
  const backendReady = await checkPort(8080, 60);
  if (backendReady) {
    console.log("  ✓ Backend ready\n");
  } else {
    console.log("  ⚠ Backend not responding, UI will show errors\n");
  }

  // 2. Frontend (Vite dev server)
  const frontendDir = resolve(projectRoot, "frontend");
  if (existsSync(resolve(frontendDir, "package.json"))) {
    console.log("▹ Starting frontend...");
    // Check if node_modules exists
    if (!existsSync(resolve(frontendDir, "node_modules"))) {
      console.log("  Installing frontend dependencies...");
      const npm = process.platform === "win32" ? "npm.cmd" : "npm";
      await run(npm, ["install"], { cwd: frontendDir });
    }
    const npx = process.platform === "win32" ? "npx.cmd" : "npx";
    const vite = spawn(npx, ["vite", "--host", "0.0.0.0"], {
      cwd: frontendDir,
      stdio: "pipe",
    });
    vite.stderr.on("data", (d) => process.stderr.write(d));
    process.on("exit", () => vite.kill());
  }

  // Wait for frontend
  console.log("  Waiting for frontend (port 5173)...");
  const frontendReady = await checkPort(5173, 30);
  if (frontendReady) {
    console.log("  ✓ Frontend ready\n");
  } else {
    console.log("  ⚠ Frontend not ready\n");
  }

  // 3. Open browser
  const url = "http://localhost:5173";
  console.log(`━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━`);
  console.log(`  OfferPilot UI → ${url}`);
  console.log(`━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n`);

  if (openBrowser) {
    try {
      openUrl(url);
    } catch {
      console.log(`  Open ${url} in your browser`);
    }
  }

  // Keep running
  console.log("Press Ctrl+C to stop all services\n");
  await new Promise(() => {}); // wait forever
}

export async function initProject({ targetDir }) {
  const { mkdirSync, writeFileSync } = await import("fs");

  console.log("\n OfferPilot init\n");
  console.log(`Creating project in ${targetDir}...\n`);

  mkdirSync(targetDir, { recursive: true });

  // docker-compose.yml
  writeFileSync(
    resolve(targetDir, "docker-compose.yml"),
    `services:
  mysql:
    image: mysql:8.4
    environment:
      MYSQL_ROOT_PASSWORD: \${OFFERPILOT_MYSQL_ROOT_PASSWORD:-offerpilot-root}
      MYSQL_DATABASE: offerpilot
      MYSQL_USER: \${OFFERPILOT_MYSQL_USER:-offerpilot}
      MYSQL_PASSWORD: \${OFFERPILOT_MYSQL_PASSWORD:-offerpilot}
    ports: ["3306:3306"]
    volumes: [mysql_data:/var/lib/mysql]
  redis:
    image: redis:7.4
    ports: ["6379:6379"]
volumes:
  mysql_data:
`
  );
  console.log("  ✓ docker-compose.yml");

  // .mcp.json
  writeFileSync(
    resolve(targetDir, ".mcp.json"),
    JSON.stringify(
      {
        mcpServers: {
          offerpilot: {
            command: "npx",
            args: ["offerpilot-mcp"],
            description: "OfferPilot 校招投递追踪工具",
          },
        },
      },
      null,
      2
    ) + "\n"
  );
  console.log("  ✓ .mcp.json");

  // Skill
  mkdirSync(resolve(targetDir, ".claude", "skills"), { recursive: true });
  writeFileSync(
    resolve(targetDir, ".claude", "skills", "offerpilot.md"),
    `# OfferPilot — 校招投递追踪工具
## MCP Tools
| Tool | 用途 |
|------|------|
| list_applications | 列出投递 |
| add_application | 新增投递 |
| edit_application | 编辑投递 |
| update_status | 更新状态 |
| get_dashboard | 看板总览 |
| ingest_signal | 导入信号 |
`
  );
  console.log("  ✓ .claude/skills/offerpilot.md");

  console.log(`\nDone! Next steps:`);
  console.log(`  cd ${targetDir}`);
  console.log(`  offerpilot ui          # Start everything, opens browser\n`);
}
