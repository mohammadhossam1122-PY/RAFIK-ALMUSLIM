import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/services/audio_service.dart';
import '../../../core/services/storage_service.dart';
import '../../../data/models/muezzin_model.dart';

class MuezzinSelectorDialog extends StatefulWidget {
  final String currentMuezzinId;
  final ValueChanged<String> onSelected;

  const MuezzinSelectorDialog({
    super.key,
    required this.currentMuezzinId,
    required this.onSelected,
  });

  static Future<void> show(BuildContext context, {
    required String currentMuezzinId,
    required ValueChanged<String> onSelected,
  }) {
    return showDialog(
      context: context,
      builder: (context) => MuezzinSelectorDialog(
        currentMuezzinId: currentMuezzinId,
        onSelected: onSelected,
      ),
    );
  }

  @override
  State<MuezzinSelectorDialog> createState() => _MuezzinSelectorDialogState();
}

class _MuezzinSelectorDialogState extends State<MuezzinSelectorDialog> {
  late String _selectedId;
  final AudioService _audioService = AudioService();

  @override
  void initState() {
    super.initState();
    _selectedId = widget.currentMuezzinId;
  }

  @override
  void dispose() {
    _audioService.stop();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final muezzins = Muezzin.availableMuezzins;

    return AlertDialog(
      title: const Row(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Icon(Icons.volume_up, color: AppTheme.gold),
          SizedBox(width: 8),
          Text(
            'اختيار صوت الأذان والمؤذن',
            style: TextStyle(fontWeight: FontWeight.bold, fontSize: 18),
          ),
        ],
      ),
      content: SizedBox(
        width: double.maxFinite,
        child: ListView.separated(
          shrinkWrap: true,
          itemCount: muezzins.length,
          separatorBuilder: (_, __) => const Divider(height: 1),
          itemBuilder: (context, index) {
            final muezzin = muezzins[index];
            final isSelected = muezzin.id == _selectedId;

            return ValueListenableBuilder<String?>(
              valueListenable: _audioService.currentPlayingIdNotifier,
              builder: (context, playingId, _) {
                final isPlayingThis = playingId == muezzin.id;

                return ListTile(
                  contentPadding: const EdgeInsets.symmetric(horizontal: 4, vertical: 4),
                  leading: Radio<String>(
                    value: muezzin.id,
                    groupValue: _selectedId,
                    activeColor: AppTheme.gold,
                    onChanged: (val) {
                      if (val != null) {
                        setState(() {
                          _selectedId = val;
                        });
                      }
                    },
                  ),
                  title: Text(
                    muezzin.name,
                    style: TextStyle(
                      fontWeight: isSelected ? FontWeight.bold : FontWeight.normal,
                      color: isSelected ? AppTheme.gold : null,
                    ),
                  ),
                  subtitle: Text(
                    muezzin.location,
                    style: const TextStyle(fontSize: 12),
                  ),
                  trailing: IconButton(
                    icon: Icon(
                      isPlayingThis ? Icons.pause_circle_filled : Icons.play_circle_fill,
                      color: isPlayingThis ? Colors.green : AppTheme.gold,
                      size: 32,
                    ),
                    tooltip: isPlayingThis ? 'إيقاف الاستماع' : 'استماع للأذان',
                    onPressed: () {
                      _audioService.playAudio(muezzin.audioUrl, id: muezzin.id);
                    },
                  ),
                  onTap: () {
                    setState(() {
                      _selectedId = muezzin.id;
                    });
                  },
                );
              },
            );
          },
        ),
      ),
      actions: [
        TextButton(
          onPressed: () {
            _audioService.stop();
            Navigator.pop(context);
          },
          child: const Text('إلغاء'),
        ),
        ElevatedButton(
          style: ElevatedButton.styleFrom(
            backgroundColor: AppTheme.gold,
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
          ),
          onPressed: () async {
            _audioService.stop();
            final storage = await StorageService.getInstance();
            await storage.setSelectedMuezzinId(_selectedId);
            widget.onSelected(_selectedId);
            if (context.mounted) {
              Navigator.pop(context);
            }
          },
          child: const Text('حفظ واختيار', style: TextStyle(color: Colors.black, fontWeight: FontWeight.bold)),
        ),
      ],
    );
  }
}
