# 🛡️ سجل وقواعد المحظورات الشاملة (Guardian Master Blacklist)
### تطبيق رفيق المسلم (Rafiq Al-Muslim) — الإصدار 2.0.0

تم دمج وتحديث هذه القواعد بالكامل لتشمل أكثر من **690 قاعدة وموقع ونمط بحث محظور** تعمل على مدار الساعة في الخلفية عبر خدمة الوصول المتقدمة.

---

## ⚡ السلوك الأمني التلقائي الثلاثي:
عند رصد أي من هذه الروابط أو المواقع أو الكلمات في أي متصفح (مثل Chrome، Edge، Firefox، Samsung Internet) أو تطبيقات التواصل أو محركات البحث:
1. **🧹 مسح فوري وتفريغ تام (Auto-Erase):** يتم تفريغ شريط العناوين وحقل البحث ومحو ما كُتب فوراً.
2. **🚫 إغلاق الصفحة والرجوع للخلف (Close Page):** يتم إرسال أمر النظام `GLOBAL_ACTION_BACK` لإغلاق صفحة البحث وتبويب المتصفح ومنع تحميل الموقع.
3. **⚠️ شاشة منبثقة تفاعلية في المنتصف (Modal Popup):** تظهر نافذة حوارية إسلامية في منتصف الشاشة مع الآية القرآنية الخاصة بتلك المعصية لتذكير العبد بربه وشارات تأكيد الحظر وزر الاستغفار.

---

## 📑 الأقسام والأنماط المشمولة في قاعدة البيانات:

### 1. أنماط الروابط ومعاملات البحث المحظورة (Wildcard URL & Query Rules)
تمنع البحث عن أدوات التجاوز، القمار، أو المحتوى الإباحي عبر محركات البحث:
* `*.*/*p=*proxies*`, `*.*/*p=*proxy*`, `*.*/*p=*vpn*`
* `*.*/*q=*proxy*`, `*.*/*q=*vpn*`
* `*.*/*p=*betting*`, `*.*/*p=*black*jack*`, `*.*/*p=*gamble*`, `*.*/*p=*gambling*`
* `*.*/*p=*lottery*`, `*.*/*p=*lotto*`, `*.*/*p=*slots*`
* `*.*/*q=*betting*`, `*.*/*q=*black*jack*`, `*.*/*q=*gamble*`, `*.*/*q=*gambling*`
* `*.*/*q=*lottery*`, `*.*/*q=*lotto*`, `*.*/*q=*slots*`
* `google.com/*q=*dana dua*`, `google.com/*q=*dana.dua*`, `google.com/*q=*danadua*`
* `*.xxx` (حظر كافة النطاقات المنتهية بامتداد البالغين)

---

### 2. أدوات ومواقع كسر الحجب والبروكسي (Proxy & VPN Bypass Tools)
تشمل عناوين الـ IP ومواقع البروكسي وشبكات الـ VPN المستخدمة للتحايل:
* **عناوين IP محظورة:** `157.230.79.247`, `167.71.43.43`, `192.95.12.101`
* **مواقع وشبكات البروكسي والـ VPN:**
  `browsec.com`, `expressvpn.com`, `hide.me`, `hidemyass.com`, `hidester.com`, `ipvanish.com`, `kproxy.com`, `le-vpn.com`, `nordvpn.com`, `proxfree.com`, `proxysite.com`, `toolur.com`, `vpnbook.com`, `whoer.net`, `zend2.com`
* **الآية التذكيرية:** «يَسْتَخْفُونَ مِنَ النَّاسِ وَلَا يَسْتَخْفُونَ مِنَ اللَّهِ وَهُوَ مَعَهُمْ» [النساء: 108]

---

### 3. صالات القمار والمراهنات والكازينو (Gambling, Betting & Casinos)
أكثر من 100 موقع وشبكة قمار إلكتروني ومراهنات رياضية:
* `bet365.com`, `betway.com`, `888casino.com`, `888poker.com`, `888.com`, `betfair.com`, `bovada.com`, `williamhill.com`, `unibet.com`, `paddypower.com`, `bodog.eu`, `partycasino.com`, `partypoker.com`, `jackpotcity.com`, `leovegas.com`, `mansioncasino.com`, `rubyfortune.com`, `spincasino.com`, `spinpalace.com`, `sportsbetting.ag`, `uptownaces.casino`, `vegasinsider.com`, `oddsshark.com`, `covers.com` ومواقع اليانصيب `calottery.com`, `megamillions.com`, `freelotto.com` وغيرها.
* **الآية التذكيرية:** «إِنَّمَا يُرِيدُ الشَّيْطَانُ أَن يُوقِعَ بَيْنَكُمُ الْعَدَاوَةَ وَالْبَغْضَاءَ فِي الْخَمْرِ وَالْمَيْسِرِ وَيَصُدَّكُمْ عَن ذِكْرِ اللَّهِ وَعَنِ الصَّلَاةِ ۖ فَهَلْ أَنتُم مُّنتَهُونَ» [المائدة: 91]

---

### 4. مواقع وتطبيقات التعارف والمواعدة (Dating & Hookup Networks)
تشمل أشهر شبكات وتطبيقات اللقاءات والمواعدة المحرمة:
* `tinder.com`, `bumble.com`, `okcupid.com`, `hinge.co`, `grindr.com`, `scruff.com`, `ashleymadison.com`, `benaughty.com`, `match.com`, `pof.com`, `plentyoffish.com`, `cupid.com`, `date.com`, `datehookup.com`, `zoosk.com`, `friendfinder.com`, `eharmony.com`, `elitesingles.com`, `happn.com`, `coffeemeetsbagel.com`, `blackpeoplemeet.com`, `ourtime.com`, `seniorpeoplemeet.com`, `speeddate.com` وغيرها.
* **الآية التذكيرية:** «وَلَا تَقْرَبُوا الزِّنَىٰ ۖ إِنَّهُ كَانَ فَاحِشَةً وَسَاءَ سَبِيلًا» [الإسراء: 32]

---

### 5. شبكات ومواقع المحتوى الإباحي والبالغين (Adult & Pornographic Portals)
أكثر من 300 شبكة وموقع عالمي وعربي للمواد الإباحية:
* `pornhub.com`, `xvideos.com`, `xnxx.com`, `brazzers.com`, `redtube.com`, `xhamster.com`, `youporn.com`, `youjizz.com`, `spankbang.com`, `tube8.com`, `stripchat.com`, `cams.com`, `imlive.com`, `eporner.com`, `beeg.com`, `porn.com`, `tnaflix.com`, `thumbzilla.com`, `hustler.com`, `playboy.com`, `hentaihaven.org`, `fakku.net`, والمواقع العربية المشبوهة: `arabysexy.mobi`, `arxnxxxhd.com`, `sexalarab.com`, `sexarabii.com`, `pornarab.bar`, `newarabsex.com`, `xnxx-arabic.com`, `xvideos-ar.com`, `zebawy.com` وغيرها.
* **الآية التذكيرية:** «قُل لِّلْمُؤْمِنِينَ يَغُضُّوا۟ مِنْ أَبْصَٰرِهِمْ وَيَحْفَظُوا۟ فُرُوجَهُمْ ۚ ذَٰلِكَ أَزْكَىٰ لَهُمْ ۗ إِنَّ اللَّهَ خَبِيرٌ بِمَا يَصْنَعُونَ» [النور: 30]

---

### 6. الشتائم والسباب وازدراء الأديان (Profanity & Blasphemy)
* كافة ألفاظ الشتم، واللعن، وقذف الأعراض بالفصحى ومختلف اللهجات.
* عبارات سب الذات الإلهية أو الدين أو الأنبياء أو الاستهزاء بالقرآن.
* **الآية التذكيرية:** «مَا يَلْفِظُ مِن قَوْلٍ إِلَّا لَدَيْهِ رَقِيبٌ عَتِيدٌ» [ق: 18] و «قُلْ أَبِاللَّهِ وَآيَاتِهِ وَرَسُولِهِ كُنتُمْ تَسْتَهْزِئُونَ» [التوبة: 65]

### 6. التطبيقات والمواقع المستثناة والمسموحة كلياً (Whitelisted & Exempted Services)
> [!TIP]
> هذه التطبيقات والمواقع مستثناة رسمياً وبصورة قاطعة من أي حظر أو إغلاق للصفحات، وتعمل بكامل حريتها:

| اسم الخدمة | النطاق المسموح (Domain) | الحزمة في أندرويد (App Package) |
| :--- | :--- | :--- |
| **YouTube** | `youtube.com` | `com.google.android.youtube` |
| **WhatsApp** | `whatsapp.com` | `com.whatsapp`, `com.whatsapp.w4b` |
| **Facebook** | `facebook.com` | `com.facebook.katana`, `com.facebook.orca`, `com.facebook.lite` |
| **Instagram** | `instagram.com` | `com.instagram.android` |
| **TikTok** | `tiktok.com` | `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill` |
| **X (Twitter)** | `x.com` | `com.twitter.android` |
| **Discord** | `discord.com` | `com.discord` |
| **Reddit** | `reddit.com` | `com.reddit.frontpage` |
| **Netflix** | `netflix.com` | `com.netflix.mediaclient` |
| **Disney+** | `disneyplus.com` | `com.disney.disneyplus` |
| **Prime Video** | `primevideo.com` | `com.amazon.avod.thirdpartyclient` |
| **Twitch** | `twitch.tv` | `tv.twitch.android.app` |
| **Pinterest** | `pinterest.com` | `com.pinterest` |
| **LinkedIn** | `linkedin.com` | `com.linkedin.android` |
| **Tumblr** | `tumblr.com` | `com.tumblr` |
| **Imgur** | `imgur.com` | `com.imgur.mobile` |
| **Bluesky** | `bsky.app` | `app.bsky.android` |
| **Dailymotion** | `dailymotion.com` | `com.dailymotion.videoplayer` |
| **Fandom** | `fandom.com` | `com.fandom.app` |
| **XKCD** | `xkcd.com` | `com.xkcd.app` |

---

## 📂 ملفات المشروع:
1. **الملف البرمجي المصدري داخل الأصول:** [guardian_blacklist.json](file:///E:/noor_-daily-devotion/app/src/main/assets/guardian_blacklist.json)
2. **محرك الفحص والمطابقة الآلية:** [`ContentFilterEngine.kt`](file:///e:/noor_-daily-devotion/app/src/main/java/com/example/guardian/ContentFilterEngine.kt)
3. **خدمة خلفية النظام لإغلاق الصفحات:** [`GuardianAccessibilityService.kt`](file:///e:/noor_-daily-devotion/app/src/main/java/com/example/guardian/GuardianAccessibilityService.kt)
4. **شاشة التنبيه المنبثقة التفاعلية:** [`FloatingReminderOverlay.kt`](file:///e:/noor_-daily-devotion/app/src/main/java/com/example/guardian/FloatingReminderOverlay.kt)
