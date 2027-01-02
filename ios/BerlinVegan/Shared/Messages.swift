import BerlinVeganCore
import SwiftUI

/// Says that something is missing, with a button to try again.
struct LoadFailedRow: View {
    let message: LocalizedStringResource
    let onRetry: () async -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label(message, systemImage: "wifi.exclamationmark")
            Button(.retry) { Task { await onRetry() } }.buttonStyle(.bordered)
        }
        .padding(.vertical, 4)
    }
}

/// A short note above a list.
struct Hint: View {
    let text: LocalizedStringResource
    let icon: String

    static let storedData = Hint(text: .storedData, icon: "wifi.slash")
    static let holiday = Hint(text: .holidayHint, icon: "calendar.badge.exclamationmark")

    var body: some View {
        Label(text, systemImage: icon)
            .font(.footnote)
            .foregroundStyle(Color(.attention))
    }
}

/// Above a list that is still loading, could not be loaded or is old.
struct LoaderMessages<Item: Sendable>: View {
    let loader: DailyLoader<Item>
    let message: LocalizedStringResource

    var body: some View {
        if loader.state == .failed {
            if loader.items.isEmpty {
                LoadFailedRow(message: message) { await loader.load() }
            } else {
                Hint.storedData
            }
        } else if loader.state == .loading && loader.items.isEmpty {
            LoadingRow()
        }
    }
}

struct LoadingRow: View {
    var body: some View {
        // A list reuses its rows, and a used circle would stand still. The ID gives it a new one.
        ProgressView().id(UUID()).frame(maxWidth: .infinity).padding().listRowBackground(Color.clear)
    }
}

/// Fills a page whose content is still loading, could not be loaded or does not exist any more.
struct MissingContent: View {
    let state: LoadState
    let message: LocalizedStringResource
    let onRetry: () async -> Void

    var body: some View {
        switch state {
        case .loading:
            ProgressView()
        case .failed:
            ContentUnavailableView {
                Label(message, systemImage: "wifi.exclamationmark")
            } actions: {
                Button(.retry) { Task { await onRetry() } }.buttonStyle(.bordered)
            }
        case .ready:
            ContentUnavailableView { Label(.nothingFound, systemImage: "questionmark") }
        }
    }
}

/// Looks like the one of a list, but with more contrast.
struct Chevron: View {
    var body: some View {
        Image(systemName: "chevron.forward")
            .font(.footnote.weight(.semibold))
            .foregroundStyle(Color(.secondaryLabel))
            .accessibilityHidden(true)
    }
}

/// The row of a list that opens a page of the app. The chevron of the list has too little contrast, so it is hidden.
struct PageLink<Content: View>: View {
    let route: Route
    var showsChevron = true
    @ViewBuilder let content: Content

    var body: some View {
        NavigationLink(value: route) {
            HStack {
                content.frame(maxWidth: .infinity, alignment: .leading)
                if showsChevron { Chevron() }
            }
        }
        .navigationLinkIndicatorVisibility(.hidden)
    }
}

/// Explains something and has one button.
struct InfoCard<Action: View>: View {
    let title: LocalizedStringResource
    let text: LocalizedStringResource
    let icon: String
    @ViewBuilder let action: Action

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label {
                Text(title).font(.headline)
            } icon: {
                Image(systemName: icon).foregroundStyle(.tint)
            }
            Text(text).font(.subheadline)
            action
        }
        .padding(.vertical, 4)
    }
}

/// A small word that stands out, such as "New".
struct Badge: View {
    let text: LocalizedStringResource

    var body: some View {
        Text(text)
            .font(.caption.weight(.semibold))
            .padding(.horizontal, 7)
            .padding(.vertical, 2)
            .foregroundStyle(Color(.onSoftGreen))
            .background(Color(.softGreen), in: .capsule)
    }
}

/// The heading of a part of a page, with an optional button to see more of it.
struct SectionHeader: View {
    let title: LocalizedStringResource
    var action: LocalizedStringResource?
    var onAction: () -> Void = {}

    var body: some View {
        HStack(alignment: .firstTextBaseline) {
            Text(title)
            Spacer()
            if let action {
                Button(action: onAction) { Text(action) }.font(.subheadline).buttonStyle(LargeTouchArea())
            }
        }
        .textCase(nil)
    }
}

/// A small icon or a short text that reacts to touches in the size that Apple recommends. It needs no more space than they do.
struct LargeTouchArea: ButtonStyle {
    private let margin = 10.0

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .foregroundStyle(.tint)
            .opacity(configuration.isPressed ? 0.4 : 1)
            // The full color is back at once, so it does not hide what the tap changes.
            .animation(nil, value: configuration.isPressed)
            .frame(minWidth: 44 - 2 * margin, minHeight: 44 - 2 * margin)
            .padding(margin)
            .contentShape(.rect)
            .padding(-margin)
    }
}

/// The start of a page without a background. A normal row would cut off its content at the round corners.
struct PageHeader<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        Section {
        } header: {
            VStack(alignment: .leading, spacing: 16) { content }
                .frame(maxWidth: .infinity, alignment: .leading)
                .font(.body)
                .foregroundStyle(Color.primary)
                .textCase(nil)
                .listRowInsets(EdgeInsets())
        }
    }
}

/// The small heading above a group of rows. The gray of the system is too light on this background.
struct GroupHeader: View {
    let title: LocalizedStringResource

    var body: some View { Text(title).foregroundStyle(Color(.muted)) }
}

/// Opens an address from the data. Without one that is safe to open, there is no button.
struct LinkButton: View {
    let title: LocalizedStringResource
    let icon: String
    let address: String?

    @Environment(\.openURL) private var openURL

    var body: some View {
        if let url = address.flatMap(safeURL) {
            ActionButton(title: title, icon: icon) { openURL(url) }
        }
    }
}

/// Shows the way in the navigation app of the user.
struct RouteButton: View {
    let link: RouteLink

    var body: some View {
        ActionButton(title: .actionRoute, icon: "arrow.triangle.turn.up.right.diamond", isMain: true) {
            // `openURL` drops links into other apps, because they could come from the data.
            Task {
                if await !UIApplication.shared.open(link.app) { await UIApplication.shared.open(link.website) }
            }
        }
    }
}

/// Buttons in one row, or one below the other if the text is very large.
struct ActionButtons<Content: View>: View {
    @ViewBuilder let content: Content

    @Environment(\.dynamicTypeSize) private var textSize

    var body: some View {
        let layout =
            textSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(spacing: 8)) : AnyLayout(HStackLayout(spacing: 8))
        layout { content }
    }
}

/// A button with its name below the icon, or next to it if the text is very large.
struct ActionButton: View {
    let title: LocalizedStringResource
    let icon: String
    var isMain = false
    let action: () -> Void

    @Environment(\.dynamicTypeSize) private var textSize

    var body: some View {
        Button(action: action) {
            Group {
                if textSize.isAccessibilitySize {
                    Label(title, systemImage: icon)
                } else {
                    VStack(spacing: 4) {
                        Image(systemName: icon).font(.title3).frame(height: 24)
                        Text(title).font(.caption2.weight(.medium)).lineLimit(1).minimumScaleFactor(0.7)
                    }
                }
            }
            .frame(maxWidth: .infinity, minHeight: 44)
        }
        .buttonBorderShape(.roundedRectangle(radius: 14))
        .buttonStyle(.borderedProminent)
        .tint(isMain ? Color.accentColor : Color(.softGreen))
        .foregroundStyle(isMain ? Color(.onAccent) : Color(.onSoftGreen))
    }
}
