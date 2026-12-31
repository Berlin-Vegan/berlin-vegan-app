import SwiftUI

/// Takes the place of a row until the first download is done, so the parts below do not move. It has about the size of
/// the real row (`PlaceRow`, `EventRow` or `ArticleLink`), in gray areas that slowly get lighter and darker.
struct PlaceholderRow: View {
    enum Kind { case place, event, article, largeArticle }

    let kind: Kind

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Group {
            if reduceMotion {
                row
            } else {
                row.phaseAnimator([1, 0.4]) { row, opacity in
                    row.opacity(opacity)
                } animation: { _ in
                    .easeInOut(duration: 1)
                }
            }
        }
        .accessibilityRepresentation { ProgressView() }
        .listRowInsets(kind == .largeArticle ? EdgeInsets() : nil)
    }

    @ViewBuilder
    private var row: some View {
        switch kind {
        case .place:
            HStack(alignment: .top, spacing: 12) {
                image
                lines(.headline, .subheadline, .subheadline, .subheadline)
            }
            .padding(.vertical, 4)
        case .event:
            lines(.headline, .subheadline, .subheadline).padding(.vertical, 2)
        case .article:
            HStack(spacing: 12) {
                image
                lines(.subheadline, .headline, .headline)
            }
        case .largeArticle:
            VStack(alignment: .leading, spacing: 0) {
                Color(.placeholder).frame(height: ArticleLink.largeImageHeight)
                lines(.subheadline, .headline).padding(.horizontal).padding(.vertical, 12)
            }
        }
    }

    private var image: some View { Color(.placeholder).smallImageFrame() }

    /// One line of text for each font. The line of the title is longer than the others.
    private func lines(_ fonts: Font...) -> some View {
        VStack(alignment: .leading, spacing: 3) {
            ForEach(Array(fonts.enumerated()), id: \.offset) { _, font in
                // The text gives the line its height, also with a larger font. Nobody sees or hears it.
                Text(verbatim: String(repeating: "x", count: font == .headline ? 22 : 14))
                    .font(font)
                    .lineLimit(1)
                    .hidden()
                    .overlay { Color(.placeholder).clipShape(.rect(cornerRadius: 4)).padding(.vertical, 2) }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
