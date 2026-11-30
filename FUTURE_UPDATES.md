# ভবিষ্যতে আপডেট করার নিয়ম

## কখনো বদলাবেন না

- Application ID: `com.antor.boipodo`
- Release Signing Key (`boipodo-release.jks`)
- Database-এ `fallbackToDestructiveMigration()` যোগ করবেন না (ব্যবহারকারীর Data মুছে যাবে)

## নতুন ফিচার যোগ করার ধাপ

1. কোড বদলান বা নতুন `.kt` ফাইল Upload করুন (`package com.antor.boipodo...` লাইন রাখুন)।
2. **Build APK** চালিয়ে Debug APK ফোনে পরীক্ষা করুন।
3. ঠিক থাকলে `RELEASE_NOTES.md` হালনাগাদ করে **Release** Workflow চালান।

## Database বদলালে (Migration)

উদাহরণ: `books` টেবিলে নতুন কলাম যোগ করা।

1. Entity-তে ফিল্ড যোগ করুন।
2. `AppDatabase.kt`-এ `version` ১ বাড়ান।
3. নতুন Migration লিখে `MIGRATIONS` তালিকায় দিন:
   ```kotlin
   private val MIGRATION_2_3 = object : Migration(2, 3) {
       override fun migrate(db: SupportSQLiteDatabase) {
           db.execSQL("ALTER TABLE books ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
       }
   }
   ```
4. পুরোনো সংস্করণ ইনস্টল করা ফোনে নতুনটি ওপরে বসিয়ে বই ও বুকমার্ক থাকছে কি না দেখুন।

## ভবিষ্যতের ফিচারের তালিকা (Version 1-এ নেই)

EPUB, বাংলা Text-to-Speech, Highlight, Text Search, Smart Notes, Reading Statistics, Book Collections,
Cloud Sync, AI ফিচার। AI যোগ করার আগে গোপনীয়তা নীতি আবার ভাবুন — এখন অ্যাপ কোনো তথ্য বাইরে পাঠায় না।

## বাকি কাজ (পরীক্ষার ভিত্তিতে)

- অ্যাপের ভেতরে EPUB রিডার (এখন ডাউনলোড করা EPUB অন্য অ্যাপে খোলে)
- আবিষ্কারের নতুন উৎস যোগ করতে `BookSources.kt`-এ `BookSource` বাস্তবায়ন করে `DiscoverRepository.kt`-এর `sources` তালিকায় দিন; হোস্ট `Net.kt`-এর `TRUSTED_HOSTS`-এ যোগ করুন (শুধু বৈধ উৎস!)
- ডাউনলোড-তালিকা এখন SharedPreferences JSON-এ; সংখ্যা বাড়লে Room টেবিলে সরানো যেতে পারে (Migration সহ)

- PDF Metadata থেকে Author পড়া (একটি Library লাগতে পারে)
- Password-protected PDF সমর্থন
- ডান-থেকে-বাঁয়ে পড়ার দিক
- Page Curl-এর ছায়া/ভাঁজ আরও বাস্তবসম্মত করা (ফোনে পরীক্ষার পর)
- Low-end ফোনে Performance যাচাই
