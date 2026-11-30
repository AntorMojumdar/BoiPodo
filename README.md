# BoiPodo (বইপড়ো)

> **PDF নয়, বই পড়ো।**

বিনামূল্যে, Offline, Privacy-focused একটি Android PDF Reader — যেখানে PDF পড়া হয় বাস্তব বইয়ের মতো পৃষ্ঠা উল্টে।

- **Application ID:** `com.antor.boipodo` (স্থায়ী — কখনো বদলাবেন না)
- **ন্যূনতম Android:** 8.0 (API 26)
- **লাইসেন্স:** MIT

## বৈশিষ্ট্য

| ক্ষেত্র | কী আছে |
|---|---|
| লাইব্রেরি | Digital Bookshelf, Grid/List, খোঁজা, সাজানো, সম্প্রতি পড়া, পড়ছি/শেষ ফিল্টার, বইয়ের তথ্য, নাম/লেখক সম্পাদনা |
| Import | Android File Picker (SAF), একাধিক PDF, Duplicate শনাক্ত, Cover, পৃষ্ঠা-সংখ্যা, Password/নষ্ট PDF-এর বার্তা |
| রিডার | Page Curl (টেনে, সোয়াইপ করে, ট্যাপ করে), ভাঁজ ও ছায়া, Double Page (ল্যান্ডস্কেপ), Zoom, পৃষ্ঠা-স্লাইডার, "পৃষ্ঠায় যান", ফুলস্ক্রিন |
| অ্যানিমেশন | বাস্তবসম্মত / মসৃণ / দ্রুত / বন্ধ |
| বুকমার্ক ও অগ্রগতি | প্রতিটি বইয়ের আলাদা বুকমার্ক, নিজে থেকে অগ্রগতি সংরক্ষণ, শেষ পৃষ্ঠা থেকে আবার শুরু |
| থিম | লাইট, সেপিয়া, ডার্ক |
| স্টোরেজ | মোট ব্যবহার, বই অনুযায়ী আকার, সরানো (নিশ্চিতকরণসহ) |
| আপডেট | GitHub Releases থেকে আপডেট খোঁজা, Release Notes, ডাউনলোড, SHA-256 যাচাই, Android Installer |
| আবিষ্কার ও ডাউনলোড | নাম/লেখক/ISBN খোঁজা (Internet Archive, Open Library, Project Gutenberg — শুধু বৈধ বই), ফিল্টার, ইতিহাস, Download Manager (ব্যাকগ্রাউন্ড, বিরতি/চালু, কিউ, যাচাই), PDF স্বয়ংক্রিয়ভাবে লাইব্রেরিতে |
| সম্পর্কে | ডেভেলপার, বাগ রিপোর্ট, ফিচার প্রস্তাব, গোপনীয়তা নীতি, লাইসেন্স, নতুন কী |
| গোপনীয়তা | লগইন/অ্যাকাউন্ট/বিজ্ঞাপন/Analytics নেই; PDF কোথাও পাঠানো হয় না; Storage Permission লাগে না |

> ইন্টারনেট ব্যবহৃত হয় বই খোঁজা/ডাউনলোড (বৈধ উৎস) ও আপডেটের জন্য; আপনার PDF কোথাও পাঠানো হয় না।

## এখনো যা নেই (সৎ তালিকা)

- PDF থেকে Author/Title স্বয়ংক্রিয়ভাবে পড়া (নাম ফাইলের নাম থেকে নেওয়া হয়; হাতে সম্পাদনা করা যায়)
- Password-protected PDF খোলা (শুধু শনাক্ত করে বার্তা দেখায়)
- ডান-থেকে-বাঁয়ে পড়ার দিক
- অ্যাপের ভেতরে EPUB পড়া (ডাউনলোড করা EPUB অন্য রিডারে খোলে)
- যেসব ফিচার ভবিষ্যতের জন্য রাখা: বাংলা TTS, Highlight, Text Search, AI (Version 1-এ নেই)

## অবস্থা: পরীক্ষা

এই কোড GitHub Actions-এ Build করা হয়। কোন ফিচার আপনার ফোনে ঠিকমতো চলছে তা নিজে পরীক্ষা করে দেখুন;
যেটা চলে না সেটা Issue হিসেবে জানান।

## মোবাইল থেকে কাজ করার গাইড

- [MOBILE_BUILD.md](MOBILE_BUILD.md) — Build করা ও APK নামানো
- [MOBILE_RELEASE.md](MOBILE_RELEASE.md) — নতুন Release প্রকাশ ও Secrets বসানো
- [FUTURE_UPDATES.md](FUTURE_UPDATES.md) — ভবিষ্যতে আপডেট করার নিয়ম

## রিপোজিটরির গঠন

```
.github/workflows/build.yml     সাধারণ Debug Build
.github/workflows/release.yml   Release প্রকাশ (Signed APK + SHA-256)
organize.sh                     মোবাইল-Upload করা ফাইল সঠিক ফোল্ডারে সাজায়
app-build.gradle.kts            app মডিউলের কনফিগ (Build-এর সময় app/-তে যায়)
debug.keystore                  Debug Build-এর স্থায়ী Key (গোপনীয় নয়)
settings.gradle.kts / gradle.properties
*.kt, AndroidManifest.xml, ...  সোর্স কোড (Build-এর সময় organize.sh সাজায়)
RELEASE_NOTES.md                পরবর্তী Release-এর বিবরণ
PRIVACY.md                      গোপনীয়তা নীতি
```

প্রযুক্তি: Kotlin, Jetpack Compose, Room, Android `PdfRenderer`। কোনো পেইড API বা Cloud নেই।
