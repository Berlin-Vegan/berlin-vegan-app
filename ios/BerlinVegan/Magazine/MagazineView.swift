import BerlinVeganCore
import SwiftUI

/// All articles except the reviews, the newest first. A review opens from its restaurant or from the search.
struct MagazineView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        let articles = model.articles
        let shown = articles.items.withoutReviews
        PageList {
            LoaderMessages(loader: articles, message: .articlesLoadFailed)
            ForEach(shown) { ArticleLink(article: $0, isLarge: $0.id == shown.first?.id) }
        }
        .navigationTitle(.tabMagazine)
        .toolbarTitleDisplayMode(.large)
        .contentMargins(.top, 12, for: .scrollContent)
        .refreshable { await articles.load(force: true) }
    }
}

/// With the image above the text if it is large, otherwise next to it.
struct ArticleLink: View {
    static let largeImageHeight: CGFloat = 210

    let article: Article
    let isLarge: Bool

    @Environment(\.dynamicTypeSize) private var textSize

    var body: some View {
        NavigationLink(value: Route.article(article.id)) {
            content.zooms(to: .article(article.id))
        }
        // Next to the large image, the chevron would only take away space.
        .navigationLinkIndicatorVisibility(isLarge ? .hidden : .automatic)
        // The large image reaches the edges of the card.
        .listRowInsets(isLarge ? EdgeInsets() : nil)
        .accessibilityIdentifier("article")
    }

    @ViewBuilder
    private var content: some View {
        if isLarge {
            VStack(alignment: .leading, spacing: 0) {
                if let image = article.image { WebImage(url: image.url).frame(height: Self.largeImageHeight) }
                summary.padding(.horizontal).padding(.vertical, 12)
            }
        } else {
            let layout = textSize.isAccessibilitySize
                ? AnyLayout(VStackLayout(alignment: .leading, spacing: 12)) : AnyLayout(HStackLayout(spacing: 12))
            layout {
                if let image = article.image { SmallImage(url: image.smallURL ?? image.url) }
                summary
            }
        }
    }

    private var summary: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(article.date.textWithYear).font(.subheadline).foregroundStyle(Color(.muted))
            Text(article.title).font(.headline).lineLimit(textSize.isAccessibilitySize ? nil : 3)
        }
    }
}
