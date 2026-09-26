class ZikrItem {
  final int id;
  final String text;
  final int count;
  final String reference;
  final String virtue;

  ZikrItem({
    required this.id,
    required this.text,
    required this.count,
    required this.reference,
    required this.virtue,
  });

  factory ZikrItem.fromJson(Map<String, dynamic> json) {
    return ZikrItem(
      id: json['id'] as int? ?? 0,
      text: json['text'] as String? ?? json['content'] as String? ?? '',
      count: json['count'] as int? ?? 1,
      reference: json['reference'] as String? ?? '',
      virtue: json['virtue'] as String? ?? '',
    );
  }
}

class AzkarCategory {
  final int id;
  final String title;
  final List<ZikrItem> items;

  AzkarCategory({
    required this.id,
    required this.title,
    required this.items,
  });

  factory AzkarCategory.fromJson(Map<String, dynamic> json) {
    var rawItems = json['array'] as List? ?? json['items'] as List? ?? [];
    return AzkarCategory(
      id: json['id'] as int? ?? 0,
      title: json['category'] as String? ?? json['title'] as String? ?? '',
      items: rawItems.map((e) => ZikrItem.fromJson(e as Map<String, dynamic>)).toList(),
    );
  }
}
