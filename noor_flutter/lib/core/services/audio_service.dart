import 'package:audio_session/audio_session.dart';
import 'package:flutter/foundation.dart';
import 'package:just_audio/just_audio.dart';

class AudioService {
  static final AudioService _instance = AudioService._internal();
  factory AudioService() => _instance;

  AudioService._internal();

  final AudioPlayer _player = AudioPlayer();
  String? _currentUrl;
  final ValueNotifier<bool> isPlayingNotifier = ValueNotifier<bool>(false);
  final ValueNotifier<String?> currentPlayingIdNotifier = ValueNotifier<String?>(null);

  Future<void> init() async {
    // Configure background audio session for iOS and Android
    try {
      final session = await AudioSession.instance;
      await session.configure(const AudioSessionConfiguration.music());
    } catch (e) {
      debugPrint('Error configuring audio session: $e');
    }

    _player.playerStateStream.listen((state) {
      isPlayingNotifier.value = state.playing && state.processingState != ProcessingState.completed;
      if (state.processingState == ProcessingState.completed) {
        currentPlayingIdNotifier.value = null;
      }
    });
  }

  Future<void> playAudio(String url, {String? id}) async {
    try {
      if (_currentUrl == url && _player.playing) {
        await _player.pause();
        currentPlayingIdNotifier.value = null;
        return;
      }
      _currentUrl = url;
      currentPlayingIdNotifier.value = id;
      await _player.setUrl(url);
      await _player.play();
    } catch (e) {
      debugPrint('Error playing audio: $e');
      currentPlayingIdNotifier.value = null;
    }
  }

  Future<void> stop() async {
    try {
      await _player.stop();
      currentPlayingIdNotifier.value = null;
    } catch (e) {
      debugPrint('Error stopping audio: $e');
    }
  }

  void dispose() {
    _player.dispose();
  }
}
