# WiFi Turbo Booster — Android Source Project

এটি একটি প্রথম সংস্করণের Android Studio প্রজেক্ট (Kotlin + Jetpack Compose)।

## এই সংস্করণে যা আছে
- Home dashboard
- Wi-Fi RSSI, band ও link-speed readout
- Cloudflare speed-test endpoint ব্যবহার করে download test
- 1.1.1.1 reachability/ping test
- Whole-home range survey-এর জন্য room-by-room signal reading ও পরামর্শ
- Free Fire gaming connection checklist ও ping monitor

## গুরুত্বপূর্ণ সীমাবদ্ধতা
- 1.1.1.1 ping Free Fire-এর game-server ping নয়।
- Android অ্যাপ রাউটারের transmit power বা hardware range বাড়াতে পারে না।
- Wi-Fi scan ও কিছু signal তথ্য Android version, permission এবং device policy অনুযায়ী সীমিত হতে পারে।
- Download test-এর ফলাফল test server, ISP এবং বর্তমান network load-এর ওপর নির্ভরশীল।
- এই প্রজেক্টে এখনো APK build বা Realme 9 4G-তে device testing করা হয়নি।

## APK বানানোর নিয়ম
1. Android Studio-তে এই project folder খুলুন।
2. Gradle sync শেষ হতে দিন (প্রথমবার ইন্টারনেট লাগবে)।
3. Build > Build Bundle(s) / APK(s) > Build APK(s) নির্বাচন করুন।
4. Debug APK সাধারণত `app/build/outputs/apk/debug/app-debug.apk`-এ তৈরি হবে।

## পরবর্তী উন্নয়ন
- অনুমতি-নির্ভর 2.4/5 GHz channel scan ও room survey history
- Jitter/packet-loss measurement with repeated samples
- Android foreground service for user-enabled monitoring
- Router admin integration only where the router provides a documented API
- Real-device testing and performance tuning
