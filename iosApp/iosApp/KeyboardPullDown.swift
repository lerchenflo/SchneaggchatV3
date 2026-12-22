import SwiftUI
import UIKit

/// Lets the user pull the keyboard down with the finger, like in every native iOS chat.
///
/// Compose has no `keyboardDismissMode`, so an empty native scroll view behind the Compose view
/// does it: UIKit moves the real keyboard for it. Compose keeps getting all touches as before.
struct KeyboardPullDown: UIViewRepresentable {
    func makeUIView(context: Context) -> KeyboardPullDownView {
        KeyboardPullDownView()
    }

    func updateUIView(_ uiView: KeyboardPullDownView, context: Context) {}
}

final class KeyboardPullDownView: UIView {
    /// The pull already starts this far above the keyboard, about the height of the chat's input bar.
    private static let inputBarHeight: CGFloat = 60

    private let scrollView = KeyboardPullDownScrollView()
    private var displayLink: CADisplayLink?

    /// The last keyboard frame Compose was told, in screen coordinates.
    private var reportedFrame = CGRect.zero

    init() {
        super.init(frame: .zero)
        isUserInteractionEnabled = false
        accessibilityElementsHidden = true

        // Floating and split keyboards on the iPad can't be pulled down
        guard UIDevice.current.userInterfaceIdiom == .phone else { return }

        scrollView.frame = bounds
        scrollView.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        addSubview(scrollView)
        scrollView.isKeyboardVisible = { [weak self] in self?.isKeyboardVisible ?? false }
        scrollView.panGestureRecognizer.addTarget(self, action: #selector(onPan))

        keyboardLayoutGuide.usesBottomSafeArea = false
        keyboardLayoutGuide.keyboardDismissPadding = Self.inputBarHeight

        let center = NotificationCenter.default
        center.addObserver(self, selector: #selector(onKeyboardDidShow),
                           name: UIResponder.keyboardDidShowNotification, object: nil)
        center.addObserver(self, selector: #selector(onKeyboardWillChangeFrame),
                           name: UIResponder.keyboardWillChangeFrameNotification, object: nil)
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not used")
    }

    override func willMove(toWindow newWindow: UIWindow?) {
        super.willMove(toWindow: newWindow)
        // The display link keeps its target alive
        if newWindow == nil { stopFollowing() }
    }

    // MARK: - Gesture

    /// Compose puts the focused text field into the scroll view that takes the touches of its
    /// screen or dialog. The pan has to sit on exactly that view: Compose lets a pan on a scroll
    /// view without content run next to its own gestures, any other one cancels its touches.
    @objc private func onKeyboardDidShow() {
        guard let touchView = window?.firstResponder?.outermostScrollView else { return }
        let pan = scrollView.panGestureRecognizer
        if pan.view !== touchView {
            touchView.addGestureRecognizer(pan)
        }
    }

    @objc private func onPan(_ pan: UIPanGestureRecognizer) {
        switch pan.state {
        case .began:
            startFollowing()
        case .ended, .cancelled, .failed:
            stopFollowing()
            // UIKit announces where the keyboard goes now. In case it does not, the input bar
            // must not stay where the finger left it.
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.1) { [weak self] in
                self?.reportKeyboardFrame(duration: 0.25)
            }
        default:
            break
        }
    }

    // MARK: - Input bar follows the keyboard

    private var isKeyboardVisible: Bool {
        guard let screen = window?.screen else { return false }
        return !reportedFrame.isEmpty && reportedFrame.minY < screen.bounds.maxY
    }

    @objc private func onKeyboardWillChangeFrame(_ notification: Notification) {
        guard let frame = notification.userInfo?[UIResponder.keyboardFrameEndUserInfoKey] as? CGRect else { return }
        reportedFrame = frame
    }

    private func startFollowing() {
        stopFollowing()
        let link = CADisplayLink(target: self, selector: #selector(onFrame))
        link.add(to: .main, forMode: .common)
        displayLink = link
    }

    private func stopFollowing() {
        displayLink?.invalidate()
        displayLink = nil
    }

    @objc private func onFrame() {
        reportKeyboardFrame(duration: 0)
    }

    /// UIKit sends no notification while the finger moves the keyboard, only the layout guide
    /// follows it. Compose only listens to the notification, so it is sent here.
    private func reportKeyboardFrame(duration: TimeInterval) {
        // Not isKeyboardVisible: the finger can push it fully out and pull it back up in one drag
        guard !reportedFrame.isEmpty, let window else { return }

        let guideFrame = convert(keyboardLayoutGuide.layoutFrame, to: window.screen.coordinateSpace)
        guard abs(guideFrame.minY - reportedFrame.minY) > 0.5 else { return }

        var frame = reportedFrame
        frame.origin.y = guideFrame.minY
        NotificationCenter.default.post(
            name: UIResponder.keyboardWillChangeFrameNotification,
            object: nil,
            userInfo: [
                UIResponder.keyboardFrameBeginUserInfoKey: reportedFrame,
                UIResponder.keyboardFrameEndUserInfoKey: frame,
                UIResponder.keyboardAnimationDurationUserInfoKey: duration,
                UIResponder.keyboardAnimationCurveUserInfoKey: UIView.AnimationCurve.easeInOut.rawValue,
                UIResponder.keyboardIsLocalUserInfoKey: true,
            ]
        )
    }
}

/// Never visible and never touched itself: only its pan gesture is used, on the Compose view.
private final class KeyboardPullDownScrollView: UIScrollView {
    var isKeyboardVisible: () -> Bool = { false }

    init() {
        super.init(frame: .zero)
        keyboardDismissMode = .interactive
        alwaysBounceVertical = true
        contentInsetAdjustmentBehavior = .never
        showsVerticalScrollIndicator = false
        showsHorizontalScrollIndicator = false
        scrollsToTop = false

        panGestureRecognizer.cancelsTouchesInView = false
        panGestureRecognizer.delaysTouchesBegan = false
        panGestureRecognizer.delaysTouchesEnded = false
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) is not used")
    }

    /// Sideways drags belong to Compose alone (swipe to reply, back gesture).
    override func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
        guard gestureRecognizer === panGestureRecognizer else {
            return super.gestureRecognizerShouldBegin(gestureRecognizer)
        }
        let velocity = panGestureRecognizer.velocity(in: panGestureRecognizer.view)
        return isKeyboardVisible() && abs(velocity.y) > abs(velocity.x)
    }
}

extension KeyboardPullDownScrollView: UIGestureRecognizerDelegate {
    func gestureRecognizer(
        _ gestureRecognizer: UIGestureRecognizer,
        shouldRecognizeSimultaneouslyWith otherGestureRecognizer: UIGestureRecognizer
    ) -> Bool {
        true
    }
}

private extension UIView {
    var firstResponder: UIView? {
        if isFirstResponder { return self }
        for subview in subviews {
            if let found = subview.firstResponder { return found }
        }
        return nil
    }

    var outermostScrollView: UIScrollView? {
        sequence(first: self, next: \.superview).compactMap { $0 as? UIScrollView }.last
    }
}
