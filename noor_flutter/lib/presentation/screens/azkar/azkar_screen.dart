import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../data/models/azkar_model.dart';
import '../../../data/repositories/azkar_repository.dart';

class AzkarScreen extends StatefulWidget {
  const AzkarScreen({super.key});

  @override
  State<AzkarScreen> createState() => _AzkarScreenState();
}

class _AzkarScreenState extends State<AzkarScreen> {
  final AzkarRepository _repo = AzkarRepository();
  String _searchQuery = '';

  @override
  void initState() {
    super.initState();
    _loadAzkar();
  }

  Future<void> _loadAzkar() async {
    await _repo.init();
    setState(() {});
  }

  @override
  Widget build(BuildContext context) {
    final categories = _repo.getCategories();
    final filtered = categories.where((c) => c.title.contains(_searchQuery.trim())).toList();

    return Scaffold(
      appBar: AppBar(
        title: const Text('حصن المسلم والأذكار', style: TextStyle(fontWeight: FontWeight.bold)),
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.all(12),
            child: TextField(
              textDirection: TextDirection.rtl,
              decoration: InputDecoration(
                hintText: 'ابحث في الأذكار والأدعية...',
                prefixIcon: const Icon(Icons.search, color: AppTheme.gold),
                filled: true,
                fillColor: Theme.of(context).cardTheme.color,
                border: OutlineInputBorder(
                  borderRadius: BorderRadius.circular(14),
                  borderSide: BorderSide.none,
                ),
              ),
              onChanged: (val) {
                setState(() => _searchQuery = val);
              },
            ),
          ),
          Expanded(
            child: categories.isEmpty
                ? const Center(child: CircularProgressIndicator(color: AppTheme.gold))
                : ListView.builder(
                    padding: const EdgeInsets.symmetric(horizontal: 12),
                    itemCount: filtered.length,
                    itemBuilder: (context, index) {
                      final category = filtered[index];
                      return Card(
                        margin: const EdgeInsets.symmetric(vertical: 4),
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                        child: ListTile(
                          leading: Container(
                            width: 36,
                            height: 36,
                            decoration: BoxDecoration(
                              color: AppTheme.gold.withOpacity(0.12),
                              shape: BoxShape.circle,
                            ),
                            child: const Icon(Icons.menu_book, color: AppTheme.gold, size: 20),
                          ),
                          title: Text(
                            category.title,
                            style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15),
                          ),
                          subtitle: Text(
                            '${category.items.length} ذِكْر ودعاء',
                            style: TextStyle(
                              fontSize: 12,
                              color: Theme.of(context).colorScheme.onSurface.withOpacity(0.6),
                            ),
                          ),
                          trailing: const Icon(Icons.arrow_forward_ios, size: 14),
                          onTap: () {
                            Navigator.push(
                              context,
                              MaterialPageRoute(
                                builder: (_) => ZikrCategoryDetailScreen(category: category),
                              ),
                            );
                          },
                        ),
                      );
                    },
                  ),
          ),
        ],
      ),
    );
  }
}

class ZikrCategoryDetailScreen extends StatefulWidget {
  final AzkarCategory category;
  const ZikrCategoryDetailScreen({super.key, required this.category});

  @override
  State<ZikrCategoryDetailScreen> createState() => _ZikrCategoryDetailScreenState();
}

class _ZikrCategoryDetailScreenState extends State<ZikrCategoryDetailScreen> {
  late Map<int, int> _counts;

  @override
  void initState() {
    super.initState();
    _counts = {for (var i = 0; i < widget.category.items.length; i++) i: widget.category.items[i].count};
  }

  void _decrementCount(int index) {
    if ((_counts[index] ?? 0) > 0) {
      setState(() {
        _counts[index] = _counts[index]! - 1;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final items = widget.category.items;

    return Scaffold(
      appBar: AppBar(
        title: Text(widget.category.title, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16)),
      ),
      body: ListView.builder(
        padding: const EdgeInsets.all(12),
        itemCount: items.length,
        itemBuilder: (context, index) {
          final item = items[index];
          final remaining = _counts[index] ?? item.count;
          final isDone = remaining == 0;

          return Card(
            margin: const EdgeInsets.symmetric(vertical: 6),
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(16),
              side: BorderStroke(isDone ? 1.5 : 0.8, isDone ? Colors.green : AppTheme.goldBorder.withOpacity(0.3)),
            ),
            child: Padding(
              padding: const EdgeInsets.all(16),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Text(
                    item.text,
                    textAlign: TextAlign.justify,
                    textDirection: TextDirection.rtl,
                    style: const TextStyle(fontSize: 17, height: 1.8),
                  ),
                  if (item.virtue.isNotEmpty) ...[
                    const SizedBox(height: 8),
                    Text(
                      item.virtue,
                      textDirection: TextDirection.rtl,
                      style: TextStyle(
                        fontSize: 13,
                        color: Theme.of(context).colorScheme.onSurface.withOpacity(0.7),
                        fontStyle: FontStyle.italic,
                      ),
                    ),
                  ],
                  const SizedBox(height: 12),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      if (item.reference.isNotEmpty)
                        Expanded(
                          child: Text(
                            item.reference,
                            style: const TextStyle(fontSize: 11, color: Colors.grey),
                          ),
                        ),
                      InkWell(
                        onTap: () => _decrementCount(index),
                        borderRadius: BorderRadius.circular(12),
                        child: Container(
                          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                          decoration: BoxDecoration(
                            color: isDone ? Colors.green : AppTheme.gold,
                            borderRadius: BorderRadius.circular(12),
                          ),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(
                                isDone ? Icons.check : Icons.touch_app,
                                color: isDone ? Colors.white : Colors.black,
                                size: 18,
                              ),
                              const SizedBox(width: 6),
                              Text(
                                isDone ? 'اكتمل' : 'المتبقي: $remaining',
                                style: TextStyle(
                                  fontWeight: FontWeight.bold,
                                  color: isDone ? Colors.white : Colors.black,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),
          );
        },
      ),
    );
  }
}
