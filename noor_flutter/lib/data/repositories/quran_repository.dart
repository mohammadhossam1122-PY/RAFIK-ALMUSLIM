import 'dart:convert';
import 'package:flutter/services.dart';
import '../models/quran_models.dart';

class QuranRepository {
  static final QuranRepository _instance = QuranRepository._internal();
  factory QuranRepository() => _instance;

  QuranRepository._internal();

  final Map<int, QuranPage> _pagesCache = {};
  bool _isLoaded = false;

  Future<void> init() async {
    if (_isLoaded) return;
    try {
      final jsonString = await rootBundle.loadString('assets/data/quran_pages_extracted.json');
      final List<dynamic> jsonList = jsonDecode(jsonString);
      for (final item in jsonList) {
        final page = QuranPage.fromJson(item as Map<String, dynamic>);
        _pagesCache[page.pageNumber] = page;
      }
      _isLoaded = true;
    } catch (e) {
      // Fallback
    }
  }

  QuranPage? getPage(int pageNumber) {
    return _pagesCache[pageNumber];
  }

  int get totalPages => 604;

  static const List<SurahMeta> surahs = [
    SurahMeta(number: 1, nameAr: 'الفَاتِحَة', nameEn: 'Al-Fatiha', revelationType: RevelationType.meccan, ayahCount: 7, startPage: 1),
    SurahMeta(number: 2, nameAr: 'البَقَرَة', nameEn: 'Al-Baqarah', revelationType: RevelationType.medinan, ayahCount: 286, startPage: 2),
    SurahMeta(number: 3, nameAr: 'آل عِمْرَان', nameEn: 'Ali \'Imran', revelationType: RevelationType.medinan, ayahCount: 200, startPage: 50),
    SurahMeta(number: 4, nameAr: 'النِّسَاء', nameEn: 'An-Nisa', revelationType: RevelationType.medinan, ayahCount: 176, startPage: 77),
    SurahMeta(number: 5, nameAr: 'المَائِدَة', nameEn: 'Al-Ma\'idah', revelationType: RevelationType.medinan, ayahCount: 120, startPage: 106),
    SurahMeta(number: 6, nameAr: 'الأَنْعَام', nameEn: 'Al-An\'am', revelationType: RevelationType.meccan, ayahCount: 165, startPage: 128),
    SurahMeta(number: 7, nameAr: 'الأَعْرَاف', nameEn: 'Al-A\'raf', revelationType: RevelationType.meccan, ayahCount: 206, startPage: 151),
    SurahMeta(number: 8, nameAr: 'الأَنْفَال', nameEn: 'Al-Anfal', revelationType: RevelationType.medinan, ayahCount: 75, startPage: 177),
    SurahMeta(number: 9, nameAr: 'التَّوْبَة', nameEn: 'At-Tawbah', revelationType: RevelationType.medinan, ayahCount: 129, startPage: 187),
    SurahMeta(number: 10, nameAr: 'يُونُس', nameEn: 'Yunus', revelationType: RevelationType.meccan, ayahCount: 109, startPage: 208),
    SurahMeta(number: 11, nameAr: 'هُود', nameEn: 'Hud', revelationType: RevelationType.meccan, ayahCount: 123, startPage: 221),
    SurahMeta(number: 12, nameAr: 'يُوسُف', nameEn: 'Yusuf', revelationType: RevelationType.meccan, ayahCount: 111, startPage: 235),
    SurahMeta(number: 13, nameAr: 'الرَّعْد', nameEn: 'Ar-Ra\'d', revelationType: RevelationType.medinan, ayahCount: 43, startPage: 249),
    SurahMeta(number: 14, nameAr: 'إِبْرَاهِيم', nameEn: 'Ibrahim', revelationType: RevelationType.meccan, ayahCount: 52, startPage: 255),
    SurahMeta(number: 15, nameAr: 'الحِجْر', nameEn: 'Al-Hijr', revelationType: RevelationType.meccan, ayahCount: 99, startPage: 262),
    SurahMeta(number: 16, nameAr: 'النَّحْل', nameEn: 'An-Nahl', revelationType: RevelationType.meccan, ayahCount: 128, startPage: 267),
    SurahMeta(number: 17, nameAr: 'الإسْرَاء', nameEn: 'Al-Isra', revelationType: RevelationType.meccan, ayahCount: 111, startPage: 282),
    SurahMeta(number: 18, nameAr: 'الكَهْف', nameEn: 'Al-Kahf', revelationType: RevelationType.meccan, ayahCount: 110, startPage: 293),
    SurahMeta(number: 19, nameAr: 'مَرْيَم', nameEn: 'Maryam', revelationType: RevelationType.meccan, ayahCount: 98, startPage: 305),
    SurahMeta(number: 20, nameAr: 'طه', nameEn: 'Ta-Ha', revelationType: RevelationType.meccan, ayahCount: 135, startPage: 312),
    SurahMeta(number: 21, nameAr: 'الأَنْبِيَاء', nameEn: 'Al-Anbiya', revelationType: RevelationType.meccan, ayahCount: 112, startPage: 322),
    SurahMeta(number: 22, nameAr: 'الحَجّ', nameEn: 'Al-Hajj', revelationType: RevelationType.medinan, ayahCount: 78, startPage: 332),
    SurahMeta(number: 23, nameAr: 'المُؤْمِنُون', nameEn: 'Al-Mu\'minun', revelationType: RevelationType.meccan, ayahCount: 118, startPage: 342),
    SurahMeta(number: 24, nameAr: 'النُّور', nameEn: 'An-Nur', revelationType: RevelationType.medinan, ayahCount: 64, startPage: 350),
    SurahMeta(number: 25, nameAr: 'الفُرْقَان', nameEn: 'Al-Furqan', revelationType: RevelationType.meccan, ayahCount: 77, startPage: 359),
    SurahMeta(number: 26, nameAr: 'الشُّعَرَاء', nameEn: 'Ash-Shu\'ara', revelationType: RevelationType.meccan, ayahCount: 227, startPage: 367),
    SurahMeta(number: 27, nameAr: 'النَّمْل', nameEn: 'An-Naml', revelationType: RevelationType.meccan, ayahCount: 93, startPage: 377),
    SurahMeta(number: 28, nameAr: 'القَصَص', nameEn: 'Al-Qasas', revelationType: RevelationType.meccan, ayahCount: 88, startPage: 385),
    SurahMeta(number: 29, nameAr: 'العَنْكَبُوت', nameEn: 'Al-\'Ankabut', revelationType: RevelationType.meccan, ayahCount: 69, startPage: 396),
    SurahMeta(number: 30, nameAr: 'الرُّوم', nameEn: 'Ar-Rum', revelationType: RevelationType.meccan, ayahCount: 60, startPage: 404),
    SurahMeta(number: 31, nameAr: 'لُقْمَان', nameEn: 'Luqman', revelationType: RevelationType.meccan, ayahCount: 34, startPage: 411),
    SurahMeta(number: 32, nameAr: 'السَّجْدَة', nameEn: 'As-Sajdah', revelationType: RevelationType.meccan, ayahCount: 30, startPage: 415),
    SurahMeta(number: 33, nameAr: 'الأَحْزَاب', nameEn: 'Al-Ahzab', revelationType: RevelationType.medinan, ayahCount: 73, startPage: 418),
    SurahMeta(number: 34, nameAr: 'سَبَأ', nameEn: 'Saba', revelationType: RevelationType.meccan, ayahCount: 54, startPage: 428),
    SurahMeta(number: 35, nameAr: 'فَاطِر', nameEn: 'Fatir', revelationType: RevelationType.meccan, ayahCount: 45, startPage: 434),
    SurahMeta(number: 36, nameAr: 'يس', nameEn: 'Ya-Sin', revelationType: RevelationType.meccan, ayahCount: 83, startPage: 440),
    SurahMeta(number: 37, nameAr: 'الصَّافَّات', nameEn: 'As-Saffat', revelationType: RevelationType.meccan, ayahCount: 182, startPage: 446),
    SurahMeta(number: 38, nameAr: 'ص', nameEn: 'Sad', revelationType: RevelationType.meccan, ayahCount: 88, startPage: 453),
    SurahMeta(number: 39, nameAr: 'الزُّمَر', nameEn: 'Az-Zumar', revelationType: RevelationType.meccan, ayahCount: 75, startPage: 458),
    SurahMeta(number: 40, nameAr: 'غَافِر', nameEn: 'Ghafir', revelationType: RevelationType.meccan, ayahCount: 85, startPage: 467),
    SurahMeta(number: 41, nameAr: 'فُصِّلَت', nameEn: 'Fussilat', revelationType: RevelationType.meccan, ayahCount: 54, startPage: 477),
    SurahMeta(number: 42, nameAr: 'الشُّورَى', nameEn: 'Ash-Shura', revelationType: RevelationType.meccan, ayahCount: 53, startPage: 483),
    SurahMeta(number: 43, nameAr: 'الزُّخْرُف', nameEn: 'Az-Zukhruf', revelationType: RevelationType.meccan, ayahCount: 89, startPage: 489),
    SurahMeta(number: 44, nameAr: 'الدُّخَان', nameEn: 'Ad-Dukhan', revelationType: RevelationType.meccan, ayahCount: 59, startPage: 496),
    SurahMeta(number: 45, nameAr: 'الجَاثِيَة', nameEn: 'Al-Jathiyah', revelationType: RevelationType.meccan, ayahCount: 37, startPage: 499),
    SurahMeta(number: 46, nameAr: 'الأَحْقَاف', nameEn: 'Al-Ahqaf', revelationType: RevelationType.meccan, ayahCount: 35, startPage: 502),
    SurahMeta(number: 47, nameAr: 'مُحَمَّد', nameEn: 'Muhammad', revelationType: RevelationType.medinan, ayahCount: 38, startPage: 507),
    SurahMeta(number: 48, nameAr: 'الفَتْح', nameEn: 'Al-Fath', revelationType: RevelationType.medinan, ayahCount: 29, startPage: 511),
    SurahMeta(number: 49, nameAr: 'الحُجُرَات', nameEn: 'Al-Hujurat', revelationType: RevelationType.medinan, ayahCount: 18, startPage: 515),
    SurahMeta(number: 50, nameAr: 'ق', nameEn: 'Qaf', revelationType: RevelationType.meccan, ayahCount: 45, startPage: 518),
    SurahMeta(number: 51, nameAr: 'الذَّارِيَات', nameEn: 'Adh-Dhariyat', revelationType: RevelationType.meccan, ayahCount: 60, startPage: 520),
    SurahMeta(number: 52, nameAr: 'الطُّور', nameEn: 'At-Tur', revelationType: RevelationType.meccan, ayahCount: 49, startPage: 523),
    SurahMeta(number: 53, nameAr: 'النَّجْم', nameEn: 'An-Najm', revelationType: RevelationType.meccan, ayahCount: 62, startPage: 526),
    SurahMeta(number: 54, nameAr: 'القَمَر', nameEn: 'Al-Qamar', revelationType: RevelationType.meccan, ayahCount: 55, startPage: 528),
    SurahMeta(number: 55, nameAr: 'الرَّحْمَن', nameEn: 'Ar-Rahman', revelationType: RevelationType.medinan, ayahCount: 78, startPage: 531),
    SurahMeta(number: 56, nameAr: 'الوَاقِعَة', nameEn: 'Al-Waqi\'ah', revelationType: RevelationType.meccan, ayahCount: 96, startPage: 534),
    SurahMeta(number: 57, nameAr: 'الحَدِيد', nameEn: 'Al-Hadid', revelationType: RevelationType.medinan, ayahCount: 29, startPage: 537),
    SurahMeta(number: 58, nameAr: 'المُجَادِلَة', nameEn: 'Al-Mujadila', revelationType: RevelationType.medinan, ayahCount: 22, startPage: 542),
    SurahMeta(number: 59, nameAr: 'الحَشْر', nameEn: 'Al-Hashr', revelationType: RevelationType.medinan, ayahCount: 24, startPage: 545),
    SurahMeta(number: 60, nameAr: 'المُمْتَحَنَة', nameEn: 'Al-Mumtahanah', revelationType: RevelationType.medinan, ayahCount: 13, startPage: 549),
    SurahMeta(number: 61, nameAr: 'الصَّفّ', nameEn: 'As-Saff', revelationType: RevelationType.medinan, ayahCount: 14, startPage: 551),
    SurahMeta(number: 62, nameAr: 'الجُمُعَة', nameEn: 'Al-Jumu\'ah', revelationType: RevelationType.medinan, ayahCount: 11, startPage: 553),
    SurahMeta(number: 63, nameAr: 'المُنَافِقُون', nameEn: 'Al-Munafiqun', revelationType: RevelationType.medinan, ayahCount: 11, startPage: 554),
    SurahMeta(number: 64, nameAr: 'التَّغَابُن', nameEn: 'At-Taghabun', revelationType: RevelationType.medinan, ayahCount: 18, startPage: 556),
    SurahMeta(number: 65, nameAr: 'الطَّلَاق', nameEn: 'At-Talaq', revelationType: RevelationType.medinan, ayahCount: 12, startPage: 558),
    SurahMeta(number: 66, nameAr: 'التَّحْرِيم', nameEn: 'At-Tahrim', revelationType: RevelationType.medinan, ayahCount: 12, startPage: 560),
    SurahMeta(number: 67, nameAr: 'المُلْك', nameEn: 'Al-Mulk', revelationType: RevelationType.meccan, ayahCount: 30, startPage: 562),
    SurahMeta(number: 68, nameAr: 'القَلَم', nameEn: 'Al-Qalam', revelationType: RevelationType.meccan, ayahCount: 52, startPage: 564),
    SurahMeta(number: 69, nameAr: 'الحَاقَّة', nameEn: 'Al-Haqqah', revelationType: RevelationType.meccan, ayahCount: 52, startPage: 566),
    SurahMeta(number: 70, nameAr: 'المَعَارِج', nameEn: 'Al-Ma\'arij', revelationType: RevelationType.meccan, ayahCount: 44, startPage: 568),
    SurahMeta(number: 71, nameAr: 'نُوح', nameEn: 'Nuh', revelationType: RevelationType.meccan, ayahCount: 28, startPage: 570),
    SurahMeta(number: 72, nameAr: 'الجِنّ', nameEn: 'Al-Jinn', revelationType: RevelationType.meccan, ayahCount: 28, startPage: 572),
    SurahMeta(number: 73, nameAr: 'المُزَّمِّل', nameEn: 'Al-Muzzammil', revelationType: RevelationType.meccan, ayahCount: 20, startPage: 574),
    SurahMeta(number: 74, nameAr: 'المُدَّثِّر', nameEn: 'Al-Muddaththir', revelationType: RevelationType.meccan, ayahCount: 56, startPage: 575),
    SurahMeta(number: 75, nameAr: 'القِيَامَة', nameEn: 'Al-Qiyamah', revelationType: RevelationType.meccan, ayahCount: 40, startPage: 577),
    SurahMeta(number: 76, nameAr: 'الإِنْسَان', nameEn: 'Al-Insan', revelationType: RevelationType.medinan, ayahCount: 31, startPage: 578),
    SurahMeta(number: 77, nameAr: 'المُرْسَلَات', nameEn: 'Al-Mursalat', revelationType: RevelationType.meccan, ayahCount: 50, startPage: 580),
    SurahMeta(number: 78, nameAr: 'النَّبَأ', nameEn: 'An-Naba', revelationType: RevelationType.meccan, ayahCount: 40, startPage: 582),
    SurahMeta(number: 79, nameAr: 'النَّازِعَات', nameEn: 'An-Nazi\'at', revelationType: RevelationType.meccan, ayahCount: 46, startPage: 583),
    SurahMeta(number: 80, nameAr: 'عَبَسَ', nameEn: '\'Abasa', revelationType: RevelationType.meccan, ayahCount: 42, startPage: 585),
    SurahMeta(number: 81, nameAr: 'التَّكْوِير', nameEn: 'At-Takwir', revelationType: RevelationType.meccan, ayahCount: 29, startPage: 586),
    SurahMeta(number: 82, nameAr: 'الانْفِطَار', nameEn: 'Al-Infitar', revelationType: RevelationType.meccan, ayahCount: 19, startPage: 587),
    SurahMeta(number: 83, nameAr: 'المُطَفِّفِين', nameEn: 'Al-Mutaffifin', revelationType: RevelationType.meccan, ayahCount: 36, startPage: 587),
    SurahMeta(number: 84, nameAr: 'الانْشِقَاق', nameEn: 'Al-Inshiqaq', revelationType: RevelationType.meccan, ayahCount: 25, startPage: 589),
    SurahMeta(number: 85, nameAr: 'البُرُوج', nameEn: 'Al-Buruj', revelationType: RevelationType.meccan, ayahCount: 22, startPage: 590),
    SurahMeta(number: 86, nameAr: 'الطَّارِق', nameEn: 'At-Tariq', revelationType: RevelationType.meccan, ayahCount: 17, startPage: 591),
    SurahMeta(number: 87, nameAr: 'الأَعْلَى', nameEn: 'Al-A\'la', revelationType: RevelationType.meccan, ayahCount: 19, startPage: 591),
    SurahMeta(number: 88, nameAr: 'الغَاشِيَة', nameEn: 'Al-Ghashiyah', revelationType: RevelationType.meccan, ayahCount: 26, startPage: 592),
    SurahMeta(number: 89, nameAr: 'الفَجْر', nameEn: 'Al-Fajr', revelationType: RevelationType.meccan, ayahCount: 30, startPage: 593),
    SurahMeta(number: 90, nameAr: 'البَلَد', nameEn: 'Al-Balad', revelationType: RevelationType.meccan, ayahCount: 20, startPage: 594),
    SurahMeta(number: 91, nameAr: 'الشَّمْس', nameEn: 'Ash-Shams', revelationType: RevelationType.meccan, ayahCount: 15, startPage: 595),
    SurahMeta(number: 92, nameAr: 'اللَّيْل', nameEn: 'Al-Layl', revelationType: RevelationType.meccan, ayahCount: 21, startPage: 595),
    SurahMeta(number: 93, nameAr: 'الضُّحَى', nameEn: 'Ad-Duha', revelationType: RevelationType.meccan, ayahCount: 11, startPage: 596),
    SurahMeta(number: 94, nameAr: 'الشَّرْح', nameEn: 'Ash-Sharh', revelationType: RevelationType.meccan, ayahCount: 8, startPage: 596),
    SurahMeta(number: 95, nameAr: 'التِّين', nameEn: 'At-Tin', revelationType: RevelationType.meccan, ayahCount: 8, startPage: 597),
    SurahMeta(number: 96, nameAr: 'العَلَق', nameEn: 'Al-\'Alaq', revelationType: RevelationType.meccan, ayahCount: 19, startPage: 597),
    SurahMeta(number: 97, nameAr: 'القَدْر', nameEn: 'Al-Qadr', revelationType: RevelationType.meccan, ayahCount: 5, startPage: 598),
    SurahMeta(number: 98, nameAr: 'البَيِّنَة', nameEn: 'Al-Bayyinah', revelationType: RevelationType.medinan, ayahCount: 8, startPage: 598),
    SurahMeta(number: 99, nameAr: 'الزَّلْزَلَة', nameEn: 'Az-Zalzalah', revelationType: RevelationType.medinan, ayahCount: 8, startPage: 599),
    SurahMeta(number: 100, nameAr: 'العَادِيَات', nameEn: 'Al-\'Adiyat', revelationType: RevelationType.meccan, ayahCount: 11, startPage: 599),
    SurahMeta(number: 101, nameAr: 'القَارِعَة', nameEn: 'Al-Qari\'ah', revelationType: RevelationType.meccan, ayahCount: 11, startPage: 600),
    SurahMeta(number: 102, nameAr: 'التَّكَاثُر', nameEn: 'At-Takathur', revelationType: RevelationType.meccan, ayahCount: 8, startPage: 600),
    SurahMeta(number: 103, nameAr: 'العَصْر', nameEn: 'Al-\'Asr', revelationType: RevelationType.meccan, ayahCount: 3, startPage: 601),
    SurahMeta(number: 104, nameAr: 'الهُمَزَة', nameEn: 'Al-Humazah', revelationType: RevelationType.meccan, ayahCount: 9, startPage: 601),
    SurahMeta(number: 105, nameAr: 'الفِيل', nameEn: 'Al-Fil', revelationType: RevelationType.meccan, ayahCount: 5, startPage: 601),
    SurahMeta(number: 106, nameAr: 'قُرَيْش', nameEn: 'Quraysh', revelationType: RevelationType.meccan, ayahCount: 4, startPage: 602),
    SurahMeta(number: 107, nameAr: 'المَاعُون', nameEn: 'Al-Ma\'un', revelationType: RevelationType.meccan, ayahCount: 7, startPage: 602),
    SurahMeta(number: 108, nameAr: 'الكَوْثَر', nameEn: 'Al-Kawthar', revelationType: RevelationType.meccan, ayahCount: 3, startPage: 602),
    SurahMeta(number: 109, nameAr: 'الكَافِرُون', nameEn: 'Al-Kafirun', revelationType: RevelationType.meccan, ayahCount: 6, startPage: 603),
    SurahMeta(number: 110, nameAr: 'النَّصْر', nameEn: 'An-Nasr', revelationType: RevelationType.medinan, ayahCount: 3, startPage: 603),
    SurahMeta(number: 111, nameAr: 'المَسَد', nameEn: 'Al-Masad', revelationType: RevelationType.meccan, ayahCount: 5, startPage: 603),
    SurahMeta(number: 112, nameAr: 'الإِخْلَاص', nameEn: 'Al-Ikhlas', revelationType: RevelationType.meccan, ayahCount: 4, startPage: 604),
    SurahMeta(number: 113, nameAr: 'الفَلَق', nameEn: 'Al-Falaq', revelationType: RevelationType.meccan, ayahCount: 5, startPage: 604),
    SurahMeta(number: 114, nameAr: 'النَّاس', nameEn: 'An-Nas', revelationType: RevelationType.meccan, ayahCount: 6, startPage: 604),
  ];
}
