import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/services/storage_service.dart';
import '../../../data/models/quran_models.dart';
import '../../../data/repositories/quran_repository.dart';
import 'justified_quran_line.dart';

class QuranReaderScreen extends StatefulWidget {
  final int initialPage;
  const QuranReaderScreen({super.key, this.initialPage = 1});

  @override
  State<QuranReaderScreen> createState() => _QuranReaderScreenState();
}

class _QuranReaderScreenState extends State<QuranReaderScreen> {
  late PageController _pageController;
  int _currentPage = 1;
  bool _areControlsVisible = true;
  bool _useBoldFont = false;
  final QuranRepository _quranRepo = QuranRepository();

  @override
  void initState() {
    super.initState();
    _currentPage = widget.initialPage;
    _pageController = PageController(initialPage: _currentPage - 1);
    _loadSettings();
  }

  Future<void> _loadSettings() async {
    final storage = await StorageService.getInstance();
    setState(() {
      _useBoldFont = storage.useBoldFont();
    });
  }

  void _onPageChanged(int index) {
    setState(() {
      _currentPage = index + 1;
    });
    StorageService.getInstance().then((s) => s.setLastReadPage(_currentPage));
  }

  void _jumpToPage(int page) {
    if (page >= 1 && page <= 604) {
      _pageController.jumpToPage(page - 1);
    }
  }

  String _getSurahNameForPage(int page) {
    final surahs = QuranRepository.surahs;
    SurahMeta current = surahs.first;
    for (final s in surahs) {
      if (s.startPage <= page) {
        current = s;
      } else {
        break;
      }
    }
    return current.nameAr;
  }

  int _getJuzForPage(int page) {
    return ((page - 1) ~/ 20) + 1;
  }

  void _showSurahIndex() {
    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: Theme.of(context).scaffoldBackgroundColor,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(20)),
      ),
      builder: (context) {
        String searchQuery = '';
        return StatefulBuilder(
          builder: (context, setModalState) {
            final filtered = QuranRepository.surahs.where((s) {
              return s.nameAr.contains(searchQuery.trim()) ||
                  s.number.toString() == searchQuery.trim();
            }).toList();

            return DraggableScrollableSheet(
              initialChildSize: 0.75,
              maxChildSize: 0.9,
              minChildSize: 0.5,
              expand: false,
              builder: (context, scrollController) {
                return Column(
                  children: [
                    Container(
                      margin: const EdgeInsets.symmetric(vertical: 10),
                      width: 40,
                      height: 4,
                      decoration: BoxDecoration(
                        color: Colors.grey.withOpacity(0.4),
                        borderRadius: BorderRadius.circular(2),
                      ),
                    ),
                    const Text(
                      'فهرس سور القرآن الكريم',
                      style: TextStyle(fontSize: 18, fontWeight: FontWeight.bold),
                    ),
                    Padding(
                      padding: const EdgeInsets.all(12.0),
                      child: TextField(
                        textDirection: TextDirection.rtl,
                        decoration: InputDecoration(
                          hintText: 'ابحث باسم السورة أو رقمها...',
                          prefixIcon: const Icon(Icons.search, color: AppTheme.gold),
                          filled: true,
                          fillColor: Theme.of(context).cardTheme.color,
                          border: OutlineInputBorder(
                            borderRadius: BorderRadius.circular(14),
                            borderSide: BorderSide.none,
                          ),
                        ),
                        onChanged: (val) {
                          setModalState(() {
                            searchQuery = val;
                          });
                        },
                      ),
                    ),
                    Expanded(
                      child: ListView.separated(
                        controller: scrollController,
                        itemCount: filtered.length,
                        separatorBuilder: (_, __) => const Divider(height: 1),
                        itemBuilder: (context, idx) {
                          final surah = filtered[idx];
                          return ListTile(
                            leading: Container(
                              width: 38,
                              height: 38,
                              decoration: BoxDecoration(
                                shape: BoxShape.circle,
                                border: BorderStroke(1, AppTheme.gold),
                              ),
                              alignment: Alignment.center,
                              child: Text(
                                '${surah.number}',
                                style: const TextStyle(fontWeight: FontWeight.bold),
                              ),
                            ),
                            title: Text(
                              'سُورَةُ ${surah.nameAr}',
                              style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                            ),
                            subtitle: Text(
                              '${surah.revelationType == RevelationType.meccan ? "مكية" : "مدنية"} • ${surah.ayahCount} آيات • ص ${surah.startPage}',
                              style: TextStyle(
                                fontSize: 12,
                                color: Theme.of(context).colorScheme.onSurface.withOpacity(0.6),
                              ),
                            ),
                            trailing: const Icon(Icons.arrow_forward_ios, size: 14),
                            onTap: () {
                              Navigator.pop(context);
                              _jumpToPage(surah.startPage);
                            },
                          );
                        },
                      ),
                    ),
                  ],
                );
              },
            );
          },
        );
      },
    );
  }

  void _showJumpDialog() {
    int target = _currentPage;
    showDialog(
      context: context,
      builder: (context) {
        return AlertDialog(
          title: const Text('انتقال إلى صفحة', textAlign: TextAlign.center),
          content: TextField(
            keyboardType: TextInputType.number,
            textAlign: TextAlign.center,
            decoration: const InputDecoration(
              hintText: 'رقم الصفحة (1 - 604)',
              border: OutlineInputBorder(),
            ),
            onChanged: (val) {
              target = int.tryParse(val) ?? _currentPage;
            },
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(context),
              child: const Text('إلغاء'),
            ),
            ElevatedButton(
              style: ElevatedButton.styleFrom(backgroundColor: AppTheme.gold),
              onPressed: () {
                Navigator.pop(context);
                _jumpToPage(target);
              },
              child: const Text('انتقال', style: TextStyle(color: Colors.black)),
            ),
          ],
        );
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final paperColor = isDark ? AppTheme.darkBg : AppTheme.lightBg;

    return Scaffold(
      backgroundColor: paperColor,
      appBar: _areControlsVisible
          ? AppBar(
              backgroundColor: paperColor,
              elevation: 0,
              title: Column(
                children: [
                  Text(
                    'سورة ${_getSurahNameForPage(_currentPage)}',
                    style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16),
                  ),
                  Text(
                    'الجزء ${_getJuzForPage(_currentPage)} • صفحة $_currentPage',
                    style: TextStyle(
                      fontSize: 12,
                      color: Theme.of(context).colorScheme.onSurface.withOpacity(0.6),
                    ),
                  ),
                ],
              ),
              actions: [
                IconButton(
                  icon: const Icon(Icons.menu_book, color: AppTheme.gold),
                  tooltip: 'فهرس السور',
                  onPressed: _showSurahIndex,
                ),
                IconButton(
                  icon: const Icon(Icons.tag, color: AppTheme.gold),
                  tooltip: 'انتقال لصفحة',
                  onPressed: _showJumpDialog,
                ),
                IconButton(
                  icon: Icon(
                    _useBoldFont ? Icons.format_bold : Icons.format_size,
                    color: AppTheme.gold,
                  ),
                  tooltip: 'تبديل سمك الخط',
                  onPressed: () {
                    setState(() {
                      _useBoldFont = !_useBoldFont;
                    });
                    StorageService.getInstance().then((s) => s.setUseBoldFont(_useBoldFont));
                  },
                ),
              ],
            )
          : null,
      body: PageView.builder(
        controller: _pageController,
        reverse: true, // Native RTL Page Turning in Flutter
        itemCount: 604,
        onPageChanged: _onPageChanged,
        itemBuilder: (context, index) {
          final pageNumber = index + 1;
          final pageData = _quranRepo.getPage(pageNumber);

          return GestureDetector(
            onTap: () {
              setState(() {
                _areControlsVisible = !_areControlsVisible;
              });
            },
            child: InteractiveViewer(
              minScale: 1.0,
              maxScale: 3.0,
              child: Container(
                color: paperColor,
                padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 8),
                child: pageData == null
                    ? const Center(child: CircularProgressIndicator(color: AppTheme.gold))
                    : Column(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: pageData.lines.map((lineText) {
                          if (lineText.startsWith('سُورَةُ')) {
                            final name = lineText.replaceFirst('سُورَةُ', '').trim();
                            return Container(
                              margin: const EdgeInsets.symmetric(vertical: 2),
                              padding: const EdgeInsets.symmetric(vertical: 4),
                              decoration: BoxDecoration(
                                color: isDark ? const Color(0xFF1C1917) : const Color(0xFFF5EFE0),
                                borderRadius: BorderRadius.circular(6),
                                border: Border.all(color: AppTheme.goldBorder, width: 1.2),
                              ),
                              alignment: Alignment.center,
                              child: Text(
                                'سُورَةُ $name',
                                style: const TextStyle(
                                  fontFamily: 'UthmanicHafs',
                                  fontSize: 17.5,
                                  fontWeight: FontWeight.bold,
                                  color: AppTheme.gold,
                                ),
                              ),
                            );
                          } else if (pageNumber != 1 &&
                              lineText.contains('بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ') &&
                              !lineText.contains('ٱلۡحَمۡدُ')) {
                            return Center(
                              child: Text(
                                'بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ',
                                style: TextStyle(
                                  fontFamily: 'UthmanicHafs',
                                  fontSize: 18,
                                  color: isDark ? AppTheme.darkInk : AppTheme.lightInk,
                                ),
                              ),
                            );
                          } else {
                            return JustifiedQuranLine(
                              lineText: lineText,
                              isDark: isDark,
                              useBoldFont: _useBoldFont,
                              fontSize: 20.5,
                            );
                          }
                        }).toList(),
                      ),
              ),
            ),
          );
        },
      ),
      bottomNavigationBar: _areControlsVisible
          ? Container(
              color: paperColor,
              padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
              child: Row(
                children: [
                  Text(
                    '$_currentPage',
                    style: const TextStyle(fontWeight: FontWeight.bold, color: AppTheme.gold),
                  ),
                  Expanded(
                    child: Slider(
                      value: _currentPage.toDouble(),
                      min: 1,
                      max: 604,
                      activeColor: AppTheme.gold,
                      inactiveColor: AppTheme.gold.withOpacity(0.3),
                      onChanged: (val) {
                        _jumpToPage(val.round());
                      },
                    ),
                  ),
                  const Text('604', style: TextStyle(fontSize: 12)),
                ],
              ),
            )
          : null,
    );
  }
}
