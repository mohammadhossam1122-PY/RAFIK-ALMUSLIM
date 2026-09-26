import UIKit

class KeyboardViewController: UIInputViewController {

    private let filter = KeyboardGuardianFilter.shared
    private var bannerLabel: UILabel!
    private var isBannerShowing = false

    // Arabic Keyboard Layout
    private let row1 = ["ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "د"]
    private let row2 = ["ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"]
    private let row3 = ["ذ", "ء", "ؤ", "ر", "ى", "ة", "و", "ز", "ظ"]

    // Quick Islamic Duas & Phrases
    private let quickPhrases = [
        "السلام عليكم ورحمة الله وبركاته",
        "جزاك الله خيراً",
        "صلى الله عليه وسلم",
        "أستغفر الله العظيم",
        "سبحان الله وبحمده",
        "ما شاء الله تبارك الله",
        "لا حول ولا قوة إلا بالله"
    ]

    override func viewDidLoad() {
        super.viewDidLoad()
        setupKeyboardUI()
    }

    private func setupKeyboardUI() {
        view.backgroundColor = UIColor(red: 0.12, green: 0.12, blue: 0.13, alpha: 1.0)

        let mainStack = UIStackView()
        mainStack.axis = .vertical
        mainStack.spacing = 6
        mainStack.distribution = .fillProportionally
        mainStack.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(mainStack)

        NSLayoutConstraint.activate([
            mainStack.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 4),
            mainStack.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -4),
            mainStack.topAnchor.constraint(equalTo: view.topAnchor, constant: 6),
            mainStack.bottomAnchor.constraint(equalTo: view.bottomAnchor, constant: -6)
        ])

        // 1. Top Bar: Alert Banner or Quick Islamic Phrases Scroll
        setupTopBar(in: mainStack)

        // 2. Keyboard Rows
        mainStack.addArrangedSubview(createRow(letters: row1))
        mainStack.addArrangedSubview(createRow(letters: row2))

        // Row 3 with Backspace
        let row3Stack = createRow(letters: row3)
        let deleteBtn = createSpecialButton(title: "⌫", color: UIColor(white: 0.28, alpha: 1.0)) { [weak self] in
            self?.textDocumentProxy.deleteBackward()
        }
        deleteBtn.widthAnchor.constraint(equalToConstant: 44).isActive = true
        row3Stack.insertArrangedSubview(deleteBtn, at: 0)
        mainStack.addArrangedSubview(row3Stack)

        // Row 4: Space, Return, Switch Keyboard
        mainStack.addArrangedSubview(createBottomRow())
    }

    private func setupTopBar(in mainStack: UIStackView) {
        let topBar = UIView()
        topBar.heightAnchor.constraint(equalToConstant: 38).isActive = true

        // Alert Banner (Hidden by default)
        bannerLabel = UILabel()
        bannerLabel.text = "﴿ إِنَّ رَبَّكَ لَبِالْمِرْصَادِ ﴾ تم حجب اللفظ وحفظ لسانك"
        bannerLabel.font = UIFont.boldSystemFont(ofSize: 13)
        bannerLabel.textColor = UIColor(red: 0.83, green: 0.69, blue: 0.22, alpha: 1.0) // Islamic Gold
        bannerLabel.backgroundColor = UIColor(red: 0.2, green: 0.05, blue: 0.05, alpha: 0.95)
        bannerLabel.textAlignment = .center
        bannerLabel.layer.cornerRadius = 8
        bannerLabel.layer.masksToBounds = true
        bannerLabel.layer.borderWidth = 1
        bannerLabel.layer.borderColor = UIColor(red: 0.83, green: 0.69, blue: 0.22, alpha: 0.6).cgColor
        bannerLabel.translatesAutoresizingMaskIntoConstraints = false
        bannerLabel.alpha = 0
        topBar.addSubview(bannerLabel)

        // Quick Duas Scroll View
        let scrollView = UIScrollView()
        scrollView.showsHorizontalScrollIndicator = false
        scrollView.translatesAutoresizingMaskIntoConstraints = false
        topBar.addSubview(scrollView)

        let scrollStack = UIStackView()
        scrollStack.axis = .horizontal
        scrollStack.spacing = 6
        scrollStack.translatesAutoresizingMaskIntoConstraints = false
        scrollView.addSubview(scrollStack)

        for phrase in quickPhrases {
            let btn = UIButton(type: .system)
            btn.setTitle(" \(phrase) ", for: .normal)
            btn.setTitleColor(UIColor(red: 0.83, green: 0.69, blue: 0.22, alpha: 1.0), for: .normal)
            btn.titleLabel?.font = UIFont.systemFont(ofSize: 12, weight: .semibold)
            btn.backgroundColor = UIColor(white: 0.2, alpha: 0.8)
            btn.layer.cornerRadius = 8
            btn.layer.borderWidth = 0.5
            btn.layer.borderColor = UIColor(red: 0.83, green: 0.69, blue: 0.22, alpha: 0.3).cgColor
            btn.addAction(UIAction { [weak self] _ in
                self?.textDocumentProxy.insertText(phrase + " ")
            }, for: .touchUpInside)
            scrollStack.addArrangedSubview(btn)
        }

        NSLayoutConstraint.activate([
            bannerLabel.leadingAnchor.constraint(equalTo: topBar.leadingAnchor),
            bannerLabel.trailingAnchor.constraint(equalTo: topBar.trailingAnchor),
            bannerLabel.topAnchor.constraint(equalTo: topBar.topAnchor),
            bannerLabel.bottomAnchor.constraint(equalTo: topBar.bottomAnchor),

            scrollView.leadingAnchor.constraint(equalTo: topBar.leadingAnchor),
            scrollView.trailingAnchor.constraint(equalTo: topBar.trailingAnchor),
            scrollView.topAnchor.constraint(equalTo: topBar.topAnchor),
            scrollView.bottomAnchor.constraint(equalTo: topBar.bottomAnchor),

            scrollStack.leadingAnchor.constraint(equalTo: scrollView.leadingAnchor),
            scrollStack.trailingAnchor.constraint(equalTo: scrollView.trailingAnchor),
            scrollStack.topAnchor.constraint(equalTo: scrollView.topAnchor),
            scrollStack.bottomAnchor.constraint(equalTo: scrollView.bottomAnchor),
            scrollStack.heightAnchor.constraint(equalTo: scrollView.heightAnchor)
        ])

        mainStack.addArrangedSubview(topBar)
    }

    private func createRow(letters: [String]) -> UIStackView {
        let rowStack = UIStackView()
        rowStack.axis = .horizontal
        rowStack.spacing = 4
        rowStack.distribution = .fillEqually

        for letter in letters {
            let btn = UIButton(type: .system)
            btn.setTitle(letter, for: .normal)
            btn.setTitleColor(.white, for: .normal)
            btn.titleLabel?.font = UIFont.systemFont(ofSize: 22, weight: .regular)
            btn.backgroundColor = UIColor(white: 0.24, alpha: 1.0)
            btn.layer.cornerRadius = 6
            btn.layer.shadowColor = UIColor.black.cgColor
            btn.layer.shadowOffset = CGSize(width: 0, height: 1)
            btn.layer.shadowOpacity = 0.35
            btn.layer.shadowRadius = 1
            btn.addAction(UIAction { [weak self] _ in
                self?.handleKeyPress(letter)
            }, for: .touchUpInside)
            rowStack.addArrangedSubview(btn)
        }

        return rowStack
    }

    private func createBottomRow() -> UIStackView {
        let rowStack = UIStackView()
        rowStack.axis = .horizontal
        rowStack.spacing = 6
        rowStack.distribution = .fillProportionally

        // Next Keyboard (Globe)
        let globeBtn = createSpecialButton(title: "🌐", color: UIColor(white: 0.28, alpha: 1.0)) { [weak self] in
            self?.advanceToNextInputMode()
        }
        globeBtn.widthAnchor.constraint(equalToConstant: 44).isActive = true
        rowStack.addArrangedSubview(globeBtn)

        // Space Bar
        let spaceBtn = createSpecialButton(title: "مسافة", color: UIColor(white: 0.24, alpha: 1.0)) { [weak self] in
            self?.handleSpacePress()
        }
        spaceBtn.setContentHuggingPriority(.defaultLow, for: .horizontal)
        rowStack.addArrangedSubview(spaceBtn)

        // Return Key
        let returnBtn = createSpecialButton(title: "إدخال", color: UIColor(red: 0.83, green: 0.69, blue: 0.22, alpha: 1.0)) { [weak self] in
            self?.handleReturnPress()
        }
        returnBtn.setTitleColor(.black, for: .normal)
        returnBtn.widthAnchor.constraint(equalToConstant: 64).isActive = true
        rowStack.addArrangedSubview(returnBtn)

        return rowStack
    }

    private func createSpecialButton(title: String, color: UIColor, action: @escaping () -> Void) -> UIButton {
        let btn = UIButton(type: .system)
        btn.setTitle(title, for: .normal)
        btn.setTitleColor(.white, for: .normal)
        btn.titleLabel?.font = UIFont.systemFont(ofSize: 15, weight: .bold)
        btn.backgroundColor = color
        btn.layer.cornerRadius = 6
        btn.addAction(UIAction { _ in action() }, for: .touchUpInside)
        return btn
    }

    // MARK: - Guardian Protection & Filtering

    private func handleKeyPress(_ letter: String) {
        textDocumentProxy.insertText(letter)
        checkCurrentWord()
    }

    private func handleSpacePress() {
        checkAndPurgeProfanity()
        textDocumentProxy.insertText(" ")
    }

    private func handleReturnPress() {
        checkAndPurgeProfanity()
        textDocumentProxy.insertText("\n")
    }

    private func checkCurrentWord() {
        guard let context = textDocumentProxy.documentContextBeforeInput else { return }
        let lastWord = context.components(separatedBy: CharacterSet.whitespacesAndNewlines).last ?? ""
        let result = filter.isProfane(text: lastWord)

        if result.blocked {
            purgeWord(lastWord)
        }
    }

    private func checkAndPurgeProfanity() {
        guard let context = textDocumentProxy.documentContextBeforeInput else { return }
        let lastWord = context.components(separatedBy: CharacterSet.whitespacesAndNewlines).last ?? ""
        let result = filter.isProfane(text: lastWord)

        if result.blocked {
            purgeWord(lastWord)
        }
    }

    private func purgeWord(_ word: String) {
        // 1. Delete the profane characters
        for _ in 0..<word.count {
            textDocumentProxy.deleteBackward()
        }

        // 2. Insert Pure Islamic Replacement
        textDocumentProxy.insertText(" [أَسْتَغْفِرُ اللَّهَ] ")

        // 3. Heavy Haptic Alert
        let generator = UIImpactFeedbackGenerator(style: .heavy)
        generator.impactOccurred()

        // 4. Show Islamic Reminder Banner
        showGuardianAlert()
    }

    private func showGuardianAlert() {
        guard !isBannerShowing else { return }
        isBannerShowing = true

        UIView.animate(withDuration: 0.3, animations: {
            self.bannerLabel.alpha = 1.0
        }) { _ in
            DispatchQueue.main.asyncAfter(deadline: .now() + 3.0) {
                UIView.animate(withDuration: 0.4, animations: {
                    self.bannerLabel.alpha = 0
                }) { _ in
                    self.isBannerShowing = false
                }
            }
        }
    }
}
