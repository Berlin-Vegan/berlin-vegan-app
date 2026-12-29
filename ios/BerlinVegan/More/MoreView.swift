import BerlinVeganCore
import SwiftUI

/// Everything around the app that has no section of its own.
struct MoreView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        PageList {
            Section {
                LinkRow(link: .reportPlace)
                LinkRow(link: .reportEvent)
                LinkRow(link: .joinTeam)
                LinkRow(link: .donate)
            } header: { GroupHeader(title: .moreTakePart) }
            Section {
                LinkRow(link: .cityMap)
                LinkRow(link: .googleMaps)
            } header: { GroupHeader(title: .moreOnTheWay) }
            Section {
                LinkRow(link: .contact)
                if model.developer.isUnlocked {
                    PageRow(route: .developer, label: .developer, icon: "hammer").accessibilityIdentifier("developer")
                }
                PageRow(route: .about, label: .aboutApp, icon: "info.circle")
            } header: { GroupHeader(title: .moreAbout) }
        }
        .navigationTitle(.tabMore)
        .toolbarTitleDisplayMode(.inlineLarge)
    }
}

/// A row that opens another page of the app.
struct PageRow: View {
    let route: Route
    let label: LocalizedStringResource
    let icon: String

    var body: some View {
        NavigationLink(value: route) { Label { Text(label) } icon: { Image(systemName: icon).foregroundStyle(.tint) } }
    }
}

struct AboutView: View {
    @Environment(AppModel.self) private var model

    var body: some View {
        PageList {
            Section {
                VStack(spacing: 16) {
                    SkylineView(isNight: model.isNight)
                    VStack(spacing: 4) {
                        Text(.appTitle).font(.title2.bold()).accessibilityAddTraits(.isHeader)
                        Text(.appVersion(version)).foregroundStyle(Color(.muted))
                    }
                }
                .listRowInsets(EdgeInsets())
                .listRowBackground(Color.clear)
            }
            Section {
                LinkRow(link: .feedback)
                PageRow(route: .websitePage(.privacy), label: WebsitePage.privacy.label, icon: "hand.raised")
                PageRow(route: .websitePage(.imprint), label: WebsitePage.imprint.label, icon: "doc.text")
                PageRow(route: .licenses, label: .licenses, icon: "checkmark.seal")
            }
        }
        .navigationTitle(.aboutApp)
        .navigationBarTitleDisplayMode(.inline)
    }

    private var version: String {
        let info = Bundle.main.infoDictionary ?? [:]
        return "\(info["CFBundleShortVersionString"] ?? "") (\(info["CFBundleVersion"] ?? ""))"
    }
}

/// The pages of the website that the app shows itself, with their ID in WordPress.
enum WebsitePage: Int {
    case privacy = 10799, imprint = 11485

    var label: LocalizedStringResource { self == .privacy ? .linkPrivacy : .linkImprint }

    var url: URL { URL(string: website + (self == .privacy ? "/kontakt/datenschutz/" : "/impressum/"))! }
}

/// Shows the current text of the `page`. Without a connection it names the address of the website.
struct WebsitePageView: View {
    let page: WebsitePage

    @Environment(AppModel.self) private var model
    @State private var content = PageContent.loading
    @State private var attempt = 0
    @State private var photoSelection: PhotoSelection?

    var body: some View {
        TextPage(selection: $photoSelection) {
            switch content {
            case .loading: ProgressView().frame(maxWidth: .infinity).padding(32)
            case .failed:
                LoadFailedRow(message: .pageLoadFailed) { attempt += 1 }
                Link(page.url.absoluteString, destination: page.url)
            case .loaded(let text):
                Blocks(blocks: withoutTitle(text.blocks), photos: text.photos, selection: $photoSelection)
            }
        }
        .contentMargins(.top, 16, for: .scrollContent)
        .navigationTitle(page.label)
        .task(id: attempt) {
            if case .loaded = content { return }
            content = .loading
            let repository = model.articlesRepository
            let id = page.rawValue
            content = await PageContent.load(mainPhoto: nil) { try await repository.loadPage(id) }
        }
    }

    /// The bar already shows it.
    private func withoutTitle(_ blocks: [ArticleBlock]) -> [ArticleBlock] {
        let title = String(localized: page.label)
        return Array(blocks.drop { if case .heading(let text) = $0 { text.plainText == title } else { false } })
    }
}
