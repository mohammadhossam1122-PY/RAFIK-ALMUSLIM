import 'package:flutter/material.dart';
import '../../../core/theme/app_theme.dart';

class JustifiedQuranLine extends StatelessWidget {
  final String lineText;
  final bool isDark;
  final bool useBoldFont;
  final double fontSize;
  final VoidCallback? onTap;
  final VoidCallback? onLongPress;

  const JustifiedQuranLine({
    super.key,
    required this.lineText,
    required this.isDark,
    this.useBoldFont = false,
    this.fontSize = 20.5,
    this.onTap,
    this.onLongPress,
  });

  @override
  Widget build(BuildContext context) {
    final tokens = lineText.trim().split(RegExp(r'\s+')).where((t) => t.isNotEmpty).toList();
    if (tokens.isEmpty) return const SizedBox.shrink();

    final inkColor = isDark ? AppTheme.darkInk : AppTheme.lightInk;
    const goldColor = AppTheme.gold;
    final numberRegex = RegExp(r'^[٠-٩]+$');

    return GestureDetector(
      onTap: onTap,
      onLongPress: onLongPress,
      behavior: HitTestBehavior.opaque,
      child: LayoutBuilder(
        builder: (context, constraints) {
          final totalWidth = constraints.maxWidth;
          final count = tokens.length;

          // Build TextSpan list for measurement & rendering
          final spans = tokens.map((token) {
            final isNumber = numberRegex.hasMatch(token);
            final text = isNumber ? '﴿$token﴾' : token;
            final color = isNumber ? goldColor : inkColor;
            final weight = (useBoldFont || isNumber) ? FontWeight.bold : FontWeight.normal;

            return TextSpan(
              text: text,
              style: TextStyle(
                fontFamily: 'UthmanicHafs',
                fontSize: fontSize,
                fontWeight: weight,
                color: color,
              ),
            );
          }).toList();

          if (count <= 1) {
            return Center(
              child: RichText(
                text: spans.first,
                textDirection: TextDirection.rtl,
              ),
            );
          }

          // Measure individual words
          final textPainter = TextPainter(textDirection: TextDirection.rtl);
          final wordWidths = spans.map((span) {
            textPainter.text = span;
            textPainter.layout();
            return textPainter.width;
          }).toList();

          final totalWordsWidth = wordWidths.fold<double>(0.0, (sum, w) => sum + w);
          const idealGap = 6.0;
          const maxAllowedGap = 8.5;
          const minAllowedGap = 3.5;

          // Short end lines (e.g. <= 3 words or words occupy < 65% of width) -> Center naturally
          final isShortEndLine = count <= 3 || (totalWordsWidth + (count - 1) * maxAllowedGap < totalWidth * 0.65);

          if (isShortEndLine) {
            return Row(
              mainAxisAlignment: MainAxisAlignment.center,
              textDirection: TextDirection.rtl,
              children: [
                for (int i = 0; i < count; i++) ...[
                  RichText(text: spans[i], textDirection: TextDirection.rtl),
                  if (i < count - 1) const SizedBox(width: idealGap),
                ],
              ],
            );
          }

          // Full edge-to-edge justification with subtle scaling and authentic bounds
          final desiredWordsWidth = totalWidth - (count - 1) * idealGap;
          final scale = (totalWordsWidth > 0)
              ? (desiredWordsWidth / totalWordsWidth).clamp(0.94, 1.20)
              : 1.0;

          final scaledWordsWidth = totalWordsWidth * scale;
          final remainingForGaps = totalWidth - scaledWordsWidth;
          final actualGap = (count > 1)
              ? (remainingForGaps / (count - 1)).clamp(minAllowedGap, maxAllowedGap)
              : 0.0;

          return SizedBox(
            width: totalWidth,
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              textDirection: TextDirection.rtl,
              children: [
                for (int i = 0; i < count; i++)
                  Transform.scale(
                    scaleX: scale,
                    scaleY: scale.clamp(1.0, 1.10),
                    alignment: i == 0
                        ? Alignment.centerRight
                        : (i == count - 1 ? Alignment.centerLeft : Alignment.center),
                    child: RichText(
                      text: spans[i],
                      textDirection: TextDirection.rtl,
                    ),
                  ),
              ],
            ),
          );
        },
      ),
    );
  }
}
