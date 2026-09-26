class Muezzin {
  final String id;
  final String name;
  final String location;
  final String audioUrl;

  const Muezzin({
    required this.id,
    required this.name,
    required this.location,
    required this.audioUrl,
  });

  static const List<Muezzin> availableMuezzins = [
    Muezzin(
      id: 'makkah',
      name: 'علي بن أحمد ملا',
      location: 'أذان المسجد الحرام (مكة المكرمة)',
      audioUrl: 'https://cdn.islamic.network/audio/muezzin/makkah.mp3',
    ),
    Muezzin(
      id: 'madinah',
      name: 'عصام بن مصطفى خان',
      location: 'أذان المسجد النبوي (المدينة المنورة)',
      audioUrl: 'https://cdn.islamic.network/audio/muezzin/madinah.mp3',
    ),
    Muezzin(
      id: 'alaqsa',
      name: 'أذان المسجد الأقصى',
      location: 'المسجد الأقصى المبارك (القدس الشريف)',
      audioUrl: 'https://cdn.islamic.network/audio/muezzin/alaqsa.mp3',
    ),
    Muezzin(
      id: 'abdulbasit',
      name: 'الشيخ عبد الباسط عبد الصمد',
      location: 'أذان تاريخي خاشع',
      audioUrl: 'https://cdn.islamic.network/audio/muezzin/abdulbasit.mp3',
    ),
    Muezzin(
      id: 'dughriri',
      name: 'حمد الدغريري',
      location: 'أذان الحرم المكي الشريف',
      audioUrl: 'https://cdn.islamic.network/audio/muezzin/dughriri.mp3',
    ),
  ];
}
