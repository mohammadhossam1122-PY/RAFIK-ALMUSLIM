import 'dart:convert';
import 'package:flutter/services.dart';
import '../models/azkar_model.dart';

class AzkarRepository {
  static final AzkarRepository _instance = AzkarRepository._internal();
  factory AzkarRepository() => _instance;

  AzkarRepository._internal();

  List<AzkarCategory> _categories = [];
  bool _isLoaded = false;

  Future<void> init() async {
    if (_isLoaded) return;
    try {
      final jsonString = await rootBundle.loadString('assets/data/hisn_almuslim_full.json');
      final dynamic decoded = jsonDecode(jsonString);
      if (decoded is List) {
        _categories = decoded.map((e) => AzkarCategory.fromJson(e as Map<String, dynamic>)).toList();
      } else if (decoded is Map<String, dynamic>) {
        final List<AzkarCategory> list = [];
        decoded.forEach((key, value) {
          if (value is List) {
            list.add(AzkarCategory(
              id: list.length + 1,
              title: key,
              items: value.map((item) => ZikrItem.fromJson(item is Map<String, dynamic> ? item : {'text': item.toString()})).toList(),
            ));
          }
        });
        _categories = list;
      }
      _isLoaded = true;
    } catch (e) {
      // Fallback
    }
  }

  List<AzkarCategory> getCategories() => _categories;
}
