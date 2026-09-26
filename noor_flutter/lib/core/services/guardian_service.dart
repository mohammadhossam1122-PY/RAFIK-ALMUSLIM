import 'dart:convert';
import 'package:flutter/services.dart';

class GuardianService {
  static final GuardianService _instance = GuardianService._internal();
  factory GuardianService() => _instance;

  GuardianService._internal();

  final Set<String> _blockedWords = {};
  bool _isLoaded = false;

  Future<void> init() async {
    if (_isLoaded) return;
    try {
      final jsonStr = await rootBundle.loadString('assets/data/guardian_blacklist.json');
      final dynamic data = jsonDecode(jsonStr);
      final categories = data['categories'] as Map<String, dynamic>? ?? {};

      categories.forEach((key, val) {
        if (val is Map<String, dynamic> && val['words'] is List) {
          for (final w in val['words']) {
            if (w is String && w.trim().isNotEmpty) {
              _blockedWords.add(w.trim().toLowerCase());
            }
          }
        }
      });
      _isLoaded = true;
    } catch (e) {
      // Fallback
    }
  }

  bool isBlocked(String input) {
    if (input.trim().isEmpty) return false;
    final normalized = input.trim().toLowerCase();

    for (final word in _blockedWords) {
      if (normalized.contains(word)) {
        return true;
      }
    }
    return false;
  }

  String? getMatch(String input) {
    if (input.trim().isEmpty) return null;
    final normalized = input.trim().toLowerCase();

    for (final word in _blockedWords) {
      if (normalized.contains(word)) {
        return word;
      }
    }
    return null;
  }
}
