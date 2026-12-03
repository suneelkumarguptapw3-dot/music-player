const fs = require("fs");
const path = require("path");

const files = [
    path.join(__dirname, "..", "node_modules", "@jofr", "capacitor-media-session", "android", "build.gradle"),
    path.join(__dirname, "..", "node_modules", "@capacitor", "android", "capacitor", "build.gradle"),
];

for (const file of files) {
    if (!fs.existsSync(file)) continue;
    let text = fs.readFileSync(file, "utf8");
    text = text.replaceAll("proguard-android.txt", "proguard-android-optimize.txt");
    fs.writeFileSync(file, text);
}
