const fs = require("node:fs");
const path = require("node:path");
const root = path.resolve(__dirname, "..", "..");
const source = path.join(root, "app", "src", "main", "assets", "index.html");
const targetDir = path.join(__dirname, "..", "app");
if (!fs.existsSync(source)) throw new Error("COUNTDOWN web app source not found: " + source);
fs.mkdirSync(targetDir, { recursive: true });
fs.copyFileSync(source, path.join(targetDir, "index.html"));
console.log("Prepared desktop app from the shared COUNTDOWN interface.");
