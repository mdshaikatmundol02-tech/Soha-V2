# SOHA Android Starter — Cloud Build

## GitHub থেকে APK বানানো
1. GitHub-এ `SOHA-Android` নামে একটি নতুন repository তৈরি করুন।
2. ZIP extract করে ভেতরের ফাইল ও `.github` folder-সহ সব ফাইল repository-র root-এ upload করুন।
3. Repository-র Actions tab খুলুন।
4. `Build SOHA APK` নির্বাচন করে `Run workflow` চাপুন। `main` branch-এ push করলেও build শুরু হবে।
5. সফল হলে workflow run-এর Artifacts অংশ থেকে `SOHA-debug-apk` ZIP নামিয়ে extract করুন।
6. `app-debug.apk` ফোনে install করুন। Android প্রয়োজন হলে Install unknown apps অনুমতি চাইবে।

## এই starter-এ আছে
- SOHA নামে Android app, package `com.soha.assistant`
- বাংলা UI
- Android SpeechRecognizer দিয়ে `bn-BD` ভয়েস ইনপুট
- Android TextToSpeech দিয়ে বাংলা ভয়েস আউটপুট চেষ্টা
- Android 10+ support, compile SDK 36

## এখনো নেই
এটি পূর্ণ AI assistant নয়। Hey Soha wake word, offline LLM, continuous foreground microphone service, app launching, notification access, calls/messages, alarms ও file actions পরের ধাপে যুক্ত হবে। বাংলা voice recognition/TTS ফোনে ইনস্টল করা speech engine ও voice data-এর ওপর নির্ভর করে; সব ডিভাইসে সমানভাবে নাও চলতে পারে।

ফোন কল, মেসেজ পাঠানো বা ফাইল পরিবর্তনের মতো কাজ যোগ করার সময় user confirmation বাধ্যতামূলক রাখা হবে।
