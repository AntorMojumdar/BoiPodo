#!/usr/bin/env bash
# মোবাইল ব্রাউজার থেকে Upload করলে সব ফাইল রিপোর root-এ চলে আসে।
# এই স্ক্রিপ্ট Build-এর সময় সেগুলোকে Android প্রজেক্টের সঠিক ফোল্ডারে সাজায়।
set -e
JAVA=app/src/main/java
RES=app/src/main/res
mkdir -p app/src/main

# Kotlin ফাইল: package লাইন দেখে সঠিক ফোল্ডারে
for f in *.kt; do
  [ -f "$f" ] || continue
  pkg=$(grep -m1 '^package ' "$f" | sed 's/package //; s/\r//' | tr '.' '/')
  mkdir -p "$JAVA/$pkg"
  mv "$f" "$JAVA/$pkg/"
done

# XML ফাইল: ধরন দেখে সঠিক ফোল্ডারে
for f in *.xml; do
  [ -f "$f" ] || continue
  if grep -q '<manifest' "$f"; then
    mv "$f" app/src/main/AndroidManifest.xml
  elif grep -q '<paths' "$f"; then
    mkdir -p $RES/xml && mv "$f" $RES/xml/
  elif grep -q '<resources' "$f"; then
    mkdir -p $RES/values && mv "$f" $RES/values/
  elif grep -q '<vector' "$f"; then
    mkdir -p $RES/drawable && mv "$f" $RES/drawable/
  elif grep -q '<adaptive-icon' "$f"; then
    mkdir -p $RES/mipmap-anydpi-v26 && mv "$f" $RES/mipmap-anydpi-v26/
  fi
done

# root build ফাইলে প্লাগিন লাগে না (ভার্সন settings.gradle.kts-এ আছে)
echo "// plugin versions are defined in settings.gradle.kts" > build.gradle.kts

# app মডিউলের কনফিগ ও Debug Key
[ -f app-build.gradle.kts ] && mv app-build.gradle.kts app/build.gradle.kts
[ -f debug.keystore ] && mv debug.keystore app/debug.keystore

if [ ! -f app/build.gradle.kts ]; then
  echo "ERROR: app-build.gradle.kts রিপোতে আপলোড করা হয়নি"; exit 1
fi
if [ ! -f app/debug.keystore ]; then
  echo "ERROR: debug.keystore রিপোতে আপলোড করা হয়নি"; exit 1
fi
if [ ! -f app/src/main/AndroidManifest.xml ]; then
  echo "ERROR: AndroidManifest.xml পাওয়া যায়নি"; exit 1
fi

echo "--- প্রজেক্ট কাঠামো ---"
find app -type f | sort
exit 0
