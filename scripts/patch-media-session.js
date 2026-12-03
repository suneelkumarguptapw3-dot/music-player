const fs = require('fs');

const buildFiles = [
  'node_modules/@jofr/capacitor-media-session/android/build.gradle',
  'node_modules/@capacitor-community/native-audio/android/build.gradle'
];

for (const path of buildFiles) {
  if (!fs.existsSync(path)) continue;
  let content = fs.readFileSync(path, 'utf8');
  content = content.replaceAll('proguard-android.txt', 'proguard-android-optimize.txt');
  fs.writeFileSync(path, content);
  console.log(`Patched ${path} for Gradle 9 compatibility.`);
}
