class QuranPage {
  final int pageNumber;
  final List<String> lines;

  QuranPage({
    required this.pageNumber,
    required this.lines,
  });

  factory QuranPage.fromJson(Map<String, dynamic> json) {
    return QuranPage(
      pageNumber: json['pageNumber'] as int,
      lines: List<String>.from(json['lines'] as List),
    );
  }
}

enum RevelationType { meccan, medinan }

class SurahMeta {
  final int number;
  final String nameAr;
  final String nameEn;
  final RevelationType revelationType;
  final int ayahCount;
  final int startPage;

  const SurahMeta({
    required this.number,
    required this.nameAr,
    required this.nameEn,
    required this.revelationType,
    required this.ayahCount,
    required this.startPage,
  });
}

class Ayah {
  final int number;
  final int numberInSurah;
  final String textAr;
  final int surahNumber;
  final int pageNumber;

  Ayah({
    required this.number,
    required this.numberInSurah,
    required this.textAr,
    required this.surahNumber,
    required this.pageNumber,
  });
}
