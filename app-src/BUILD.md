# Build notes (Agri Notes app)

- package com.mau.agri.notes, minSdk 24, targetSdk 34, pure framework Java (no AndroidX).
- Built with Android SDK build-tools 34.0.0 + platform android-34:
  aapt2 compile --dir res -o res.zip
  aapt2 link -o app-unsigned.apk -I android.jar --manifest AndroidManifest.xml res.zip --java gen --min-sdk-version 24 --target-sdk-version 34 --version-code 1 --version-name 1.0
  javac -encoding UTF-8 -source 8 -target 8 -classpath android.jar -d classes $(find src gen -name '*.java')
  d8 --lib android.jar --release --min-api 24 --output dex $(find classes -name '*.class')
  zip app-unsigned.apk dex/classes.dex ; zipalign -f -p 4 ; apksigner sign
- Signing keystore is kept in Instinct's vault ("Agri Notes release keystore"), alias agri.
- Content index: files.json at the repo root; PDFs in files/. The app fetches files.json on launch.
