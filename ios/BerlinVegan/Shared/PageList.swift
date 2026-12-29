import SwiftUI

/// A list with the colors of Berlin-Vegan, the same as in the Android app.
struct PageList<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        List {
            Group { content }.listRowBackground(Color(.card))
        }
        .scrollContentBackground(.hidden)
        .pageBackground()
    }
}

extension View {
    /// Looks like a section of a `PageList`, for pages that are not a list.
    func pageCard() -> some View {
        frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(.card))
            .clipShape(.rect(cornerRadius: 26))
            .padding(.horizontal)
    }

    func pageBackground() -> some View { background(Color(.page), ignoresSafeAreaEdges: .all) }
}
