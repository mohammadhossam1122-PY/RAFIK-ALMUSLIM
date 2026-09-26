import Foundation

struct KeyboardGuardianFilter {
    static let shared = KeyboardGuardianFilter()

    private let blockedWords: Set<String> = [
        // سب وشتم عام
        "شتم", "لعن", "سب", "كلب", "حمار", "حقير", "سافل", "واطي", "منحط", "تفو",
        "يلعن", "قذر", "نجس", "ياكلب", "ياحمار", "ياحقير", "ياسافل", "ياواطي", "يانجس",
        "ياخنزير", "خنزير", "وسخ", "ياوسخ", "لعنة", "تفو عليك",
        // قذف وطعن في الأعراض
        "عرص", "عرصة", "معرص", "شرموط", "شرموطة", "قحبة", "قحبه", "منيك", "منيوك",
        "متناك", "تناك", "ديوس", "دياثة", "لوطي", "مخنث", "خول", "ميبون", "فاسق",
        "فاجر", "فاجرة", "عاهرة", "عاهره", "بغي", "قواد", "كواد", "زامل", "شاذ",
        // عورات وفواحش
        "كس", "كسمك", "كسختك", "كسك", "طيز", "طيزك", "زب", "زبي", "زبك", "نيك",
        "طبون", "حواي",
        // سب الأنساب والآباء
        "ابن الكلب", "ابن الحرام", "ابن القحبة", "ابن الشرموطة",
        "يا ابن الكلب", "يا ابن الحرام", "يا ابن القحبة", "يا ابن الشرموطة",
        "يلعن والديك", "يلعن ابوك", "يلعن امك", "يلعن اهلك",
        // سب الدين والمقدسات
        "سب الله", "يلعن الله", "يلعن الدين", "سب الدين", "يلعن دين", "يلعن دينك",
        "يلعن ربك", "يلعن رب", "سب الرسول", "يلعن النبي", "القرآن محرف",
        // إنجليزي فاحش
        "fuck", "fucking", "fucker", "motherfucker", "shit", "bitch", "bastard",
        "asshole", "cunt", "dick", "cock", "pussy", "slut", "whore"
    ]

    func isProfane(text: String) -> (blocked: Bool, matchedWord: String?) {
        let cleaned = normalize(text: text)
        if cleaned.isEmpty { return (false, nil) }

        for word in blockedWords {
            let normalizedWord = normalize(text: word)
            if cleaned == normalizedWord || cleaned.contains(normalizedWord) {
                return (true, word)
            }
        }
        return (false, nil)
    }

    private func normalize(text: String) -> String {
        var str = text.lowercased().trimmingCharacters(in: .whitespacesAndNewlines)

        // Remove Arabic Diacritics (التشكيل)
        let diacritics = ["َ", "ً", "ُ", "ٌ", "ِ", "ٍ", "ْ", "ّ", "ـ"]
        for d in diacritics {
            str = str.replacingOccurrences(of: d, with: "")
        }

        // Normalize Alef & Taa Marbuta
        str = str.replacingOccurrences(of: "أ", with: "ا")
        str = str.replacingOccurrences(of: "إ", with: "ا")
        str = str.replacingOccurrences(of: "آ", with: "ا")
        str = str.replacingOccurrences(of: "ة", with: "ه")
        str = str.replacingOccurrences(of: "ى", with: "ي")

        // Collapse repeated characters (مثال: حماااار -> حمار)
        var collapsed = ""
        var prevChar: Character? = nil
        var repeatCount = 0

        for char in str {
            if char == prevChar {
                repeatCount += 1
                if repeatCount < 2 {
                    collapsed.append(char)
                }
            } else {
                prevChar = char
                repeatCount = 0
                collapsed.append(char)
            }
        }

        return collapsed
    }
}
