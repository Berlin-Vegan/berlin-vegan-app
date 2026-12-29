import BerlinVeganCore
import SwiftUI

/// A long text with photos, in lines that are not too long on an iPad.
struct TextPage<Content: View>: View {
    @Binding var selection: PhotoSelection?
    @ViewBuilder let content: Content

    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 16) { content }
                .padding(.horizontal)
                .padding(.bottom, 24)
                .frame(maxWidth: 700)
                .frame(maxWidth: .infinity)
        }
        .pageBackground()
        .navigationBarTitleDisplayMode(.inline)
        .photoViewer($selection)
    }
}
