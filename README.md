# BoiPodo (বইপড়ো)

> PDF নয়, বই পড়ো।

Offline, বিনামূল্যে, Privacy-focused Android PDF Reader।

**Application ID:** `com.antor.boipodo` (স্থায়ী, কখনো বদলাবেন না)

## বর্তমান অবস্থা — ধাপ ২

| ফিচার | অবস্থা |
|---|---|
| প্রজেক্ট স্ক্যাফোল্ড, Splash, Icon | লেখা হয়েছে, Device-এ টেস্ট হয়নি |
| PDF Import (SAF, একাধিক, Duplicate, Password/নষ্ট ফাইল শনাক্ত) | লেখা হয়েছে, টেস্ট হয়নি |
| Bookshelf (Grid/List, Search, Sort, Filter, Edit, Remove) | লেখা হয়েছে, টেস্ট হয়নি |
| Room Database + Migration কাঠামো | লেখা হয়েছে, টেস্ট হয়নি |
| GitHub Actions Debug APK Build | লেখা হয়েছে, এখনো চালানো হয়নি |
| Reader: Page Curl, Drag/Swipe/Tap, Zoom, Page Slider, Go to Page | লেখা হয়েছে, টেস্ট হয়নি |
| Bookmark, Reading Progress, Resume, Fullscreen, Animation Settings | লেখা হয়েছে, টেস্ট হয়নি |
| Double Page Mode, Light/Sepia Theme, Settings Screen, Update Checker | **এখনো তৈরি হয়নি** (ধাপ ৩–৪) |

## মোবাইল থেকে Build

1. রিপোর **Actions** ট্যাবে যান → **Build APK** → **Run workflow**।
2. Build শেষে রান খুলে নিচে **Artifacts** থেকে `BoiPodo-debug-apk` ডাউনলোড করুন (ZIP-এর ভেতরে APK)।
3. ব্যর্থ হলে রানের লাল ধাপ খুলে Log দেখুন।
