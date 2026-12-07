import SwiftUI

/// Shown on app start when the App Store has a newer version. Own view instead of a
/// UIAlertController, because a system alert can't show the skip action as small text.
struct UpdateRequiredPopup: View {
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
            Text("Update Required")
                .font(.headline)
                .accessibilityAddTraits(.isHeader)
            Text("A new version of the app is required to continue. Please update now.")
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

    private var updateButtons: some View {
        HStack(spacing: 12) {
            Button(role: .destructive, action: onCloseApp) {
                Text("Close App").frame(maxWidth: .infinity)
            }
            .buttonStyle(.bordered)

            Button(action: onUpdate) {
                Text("Update").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
        }
        .controlSize(.large)
    }

    private var skipButton: some View {
        Button(action: onSkip) {
            Text("I know what I am doing")
                .font(.caption)
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity, minHeight: 44)
                .contentShape(.rect)
        }
        .buttonStyle(.plain)
    }
}

#Preview {
    UpdateRequiredPopup(onCloseApp: {}, onUpdate: {}, onSkip: {})
}
