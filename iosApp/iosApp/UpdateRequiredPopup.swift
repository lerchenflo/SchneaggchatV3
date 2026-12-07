import ComposeApp
import SwiftUI

/// Shown on app start when the App Store has a newer version. Own view instead of a
/// UIAlertController, because a system alert can't show the skip action as small text.
struct UpdateRequiredPopup: View {
    let texts: UpdatePopupTexts
    let onCloseApp: () -> Void
    let onUpdate: () -> Void
    let onSkip: () -> Void

    var body: some View {
        ZStack {
            Rectangle()
                .fill(.ultraThinMaterial)
                .ignoresSafeArea()

            // Scrolls only when large system text makes the card taller than the screen
            ViewThatFits(in: .vertical) {
                card
                ScrollView { card }
            }
        }
    }

    private var card: some View {
        VStack(spacing: 8) {
            Text(texts.title)
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            Text(texts.message)
                .font(.subheadline)
                .multilineTextAlignment(.center)
            updateButtons
                .padding(.top, 12)
            skipButton
        }
        .padding([.top, .horizontal], 20)
        .padding(.bottom, 8)
        .background(Color(.tertiarySystemBackground), in: .rect(cornerRadius: 24))
        .frame(maxWidth: 320)
        .padding(24)
    }

    /// Side by side; stacked when a translation or large system text is too wide for that.
    private var updateButtons: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: 12) {
                closeAppButton
                updateButton
            }
            VStack(spacing: 8) {
                updateButton
                closeAppButton
            }
        }
        .controlSize(.large)
    }

    private var closeAppButton: some View {
        Button(role: .destructive, action: onCloseApp) {
            Text(texts.closeApp).frame(maxWidth: .infinity)
        }
        .buttonStyle(.bordered)
    }

    private var updateButton: some View {
        Button(action: onUpdate) {
            Text(texts.update).frame(maxWidth: .infinity)
        }
        .buttonStyle(.borderedProminent)
    }

    private var skipButton: some View {
        Button(action: onSkip) {
            Text(texts.skip)
                .font(.caption)
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity, minHeight: 44)
                .contentShape(.rect)
        }
        .buttonStyle(.plain)
    }
}

#Preview {
    UpdateRequiredPopup(
        texts: UpdatePopupTexts(
            title: "Update Required",
            message: "A new version of the app is required to continue. Please update now.",
            closeApp: "Close App",
            update: "Update",
            skip: "I know what I am doing"
        ),
        onCloseApp: {},
        onUpdate: {},
        onSkip: {}
    )
}
