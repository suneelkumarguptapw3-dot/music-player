const fs = require("fs");
const path = require("path");

const file = path.join(__dirname, "..", "node_modules", "@jofr", "capacitor-media-session", "android", "build.gradle");
if (!fs.existsSync(file)) process.exit(0);

let text = fs.readFileSync(file, "utf8");
text = text.replaceAll("proguard-android.txt", "proguard-android-optimize.txt");
fs.writeFileSync(file, text);
