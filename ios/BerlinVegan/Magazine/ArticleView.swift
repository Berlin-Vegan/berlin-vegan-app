import BerlinVeganCore
import SwiftUI

struct ArticleView: View {
    let id: Article.ID

    @Environment(AppModel.self) private var model

    var body: some View {
        if let article = model.articles.items.first(where: { $0.id == id }) {
            ArticlePage(article: article)
        } else {
            MissingContent(state: model.articles.state, message: .articleLoadFailed) { await model.articles.load() }
        }
    }
}

/// The text of an article or of a page of the website.
enum PageContent {
    case loading, failed, loaded(ArticleContent)

    /// Reading a long text takes a moment, so it happens in the background.
    @concurrent
    static func load(mainPhoto: Photo?, _ html: @Sendable () async throws -> String) async -> PageContent {
        do {
            return .loaded(try ArticleContent(html: try await html(), mainPhoto: mainPhoto))
        } catch {
            return .failed
        }
    }
}

extension View {
    /// Loads the `content` of a page, and again with each new `attempt`.
    func loads(
        _ content: Binding<PageContent>, attempt: Int, mainPhoto: Photo? = nil,
        html: @escaping @Sendable () async throws -> String
    ) -> some View {
        task(id: attempt) {
            // It runs again when the user comes back to this page, which has to stay as it was.
            if case .loaded = content.wrappedValue { return }
            content.wrappedValue = .loading
            content.wrappedValue = await PageContent.load(mainPhoto: mainPhoto, html)
        }
    }
}

private struct ArticlePage: View {
    let article: Article

    @Environment(AppModel.self) private var model
    @State private var content = PageContent.loading
    @State private var attempt = 0
    @State private var photoSelection: PhotoSelection?

    var body: some View {
        TextPage(selection: $photoSelection) {
            if mainPhoto != nil { PhotoButton(photos: photos, index: 0, selection: $photoSelection) }
            Text(article.title).font(.title.bold()).accessibilityAddTraits(.isHeader)
            Text([article.date.text(today: model.today), article.author].compactMap(\.self).joined(separator: " · "))
                .font(.subheadline)
                .foregroundStyle(Color(.muted))
            switch content {
            case .loading: ProgressView().frame(maxWidth: .infinity).padding(32)
            case .failed: LoadFailedRow(message: .articleLoadFailed) { attempt += 1 }
            case .loaded(let text): Blocks(blocks: text.blocks, photos: photos, selection: $photoSelection)
            }
        }
        .toolbar {
            if let url = URL(string: article.link) { ShareLink(item: url, subject: Text(article.title)) }
        }
        .loads($content, attempt: attempt, mainPhoto: article.mainPhoto) {
            [repository = model.articlesRepository, article] in try await repository.loadContent(article)
        }
    }

    private var mainPhoto: Photo? {
        if case .loaded(let text) = content { text.mainPhoto } else { article.mainPhoto }
    }

    private var photos: [Photo] {
        if case .loaded(let text) = content { text.photos } else { article.mainPhoto.map { [$0] } ?? [] }
    }
}

extension Article {
    /// The same shape for all, so the title is always at the same position.
    fileprivate var mainPhoto: Photo? {
        image.map { Photo(url: $0.url, width: 16, height: 9, largeURL: $0.largeURL) }
    }
}

/// The parts of a text, one below the other.
struct Blocks: View {
    let blocks: [ArticleBlock]
    /// Those of the `blocks` at the end, maybe after the main photo.
    let photos: [Photo]
    @Binding var selection: PhotoSelection?

    var body: some View {
        ForEach(blocks.indices, id: \.self) { view(for: blocks[$0], firstPhoto: photos.count - blocks[$0...].photos.count) }
    }

    @ViewBuilder
    private func view(for block: ArticleBlock, firstPhoto: Int) -> some View {
        switch block {
        case .heading(let text):
            Text(AttributedString(text)).font(.title2.bold()).accessibilityAddTraits(.isHeader)
        case .paragraph(let text):
            Text(AttributedString(text)).textSelection(.enabled)
        case .quote(let text):
            Text(AttributedString(text))
                .italic()
                .padding(.leading, 16)
                .overlay(alignment: .leading) { Capsule().fill(.tint).frame(width: 3) }
        case .listItem(let marker, let text):
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text(marker).frame(minWidth: 16, alignment: .leading)
                Text(AttributedString(text))
            }
        case .images(let images):
            if images.count == 1 {
                VStack(alignment: .leading, spacing: 6) {
                    PhotoButton(photos: photos, index: firstPhoto, selection: $selection)
                    if let caption = images[0].caption {
                        Text(caption).font(.footnote).foregroundStyle(Color(.muted))
                    }
                }
            } else {
                PhotoRow(photos: photos, indices: firstPhoto..<firstPhoto + images.count, selection: $selection)
            }
        case .video(let title, let address):
            if let url = URL(string: address) {
                Link(destination: url) {
                    Label {
                        title.isEmpty ? Text(.articleVideo) : Text("\(Text(.articleVideo)): \(title)")
                    } icon: { Image(systemName: "play.rectangle") }
                }
                .buttonStyle(.bordered)
            }
        }
    }
}
