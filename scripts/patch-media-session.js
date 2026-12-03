const fs = require('fs');
const path = 'node_modules/@jofr/capacitor-media-session/android/build.gradle';

if (!fs.existsSync(path)) {
  console.log('Media Session plugin build.gradle not found; skipping compatibility patch.');
  process.exit(0);
}

let content = fs.readFileSync(path, 'utf8');
content = content.replaceAll('proguard-android.txt', 'proguard-android-optimize.txt');
fs.writeFileSync(path, content);
console.log('Patched Media Session plugin for Gradle 9 compatibility.');
