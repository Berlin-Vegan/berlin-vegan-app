import BerlinVeganCore
import SwiftUI

enum AppSection: Hashable { case home, map, events, magazine, more }

/// A page that opens on top of a section.
enum Route: Hashable {
    case place(Place.ID)
    case event(Event.ID)
    case article(Article.ID)
    case websitePage(WebsitePage)
    case about, licenses, developer
}

/// The current section and the pages that are open in each one.
@Observable
final class Router {
    var section = AppSection.home
    var paths: [AppSection: [Route]] = [:]
    /// The day in the month of the events. Nil means today.
    var selectedEventDay: LocalDate?

    func open(_ route: Route) { paths[section, default: []].append(route) }

    subscript(path section: AppSection) -> [Route] {
        get { paths[section] ?? [] }
        set { paths[section] = newValue }
    }
}

struct RootView: View {
    @Environment(AppModel.self) private var model
    @State private var router = Router()

    var body: some View {
        TabView(selection: section) {
            Tab(.tabHome, systemImage: "house", value: .home) { page(.home) { HomeView() } }
            Tab(.tabMap, systemImage: "map", value: .map) { page(.map) { MapView() } }
            Tab(.tabEvents, systemImage: "calendar", value: .events) { page(.events) { EventsView() } }
            Tab(.tabMagazine, systemImage: "book", value: .magazine) { page(.magazine) { MagazineView() } }
            Tab(.tabMore, systemImage: "ellipsis", value: .more) { page(.more) { MoreView() } }
        }
        // The system keeps the old titles of open pages if only the language changes, so it builds all pages again.
        .id(AppLanguage.shared.language)
        .tabBarMinimizeBehavior(.onScrollDown)
        .environment(router)
        .environment(\.openURL, OpenURLAction(handler: open))
    }

    private var section: Binding<AppSection> {
        Binding {
            router.section
        } set: { section in
            // The system scrolls to the top, which is today in the list. The month goes back to today too.
            if section == .events && router.section == .events && router[path: .events].isEmpty {
                router.selectedEventDay = nil
            }
            router.section = section
        }
    }

    private func page(_ section: AppSection, @ViewBuilder content: () -> some View) -> some View {
        @Bindable var router = router
        return NavigationStack(path: $router[path: section]) {
            content().navigationDestination(for: Route.self) { route in
                switch route {
                case .place(let id): PlaceView(id: id)
                case .event(let id): EventView(id: id)
                case .article(let id): ArticleView(id: id)
                case .websitePage(let page): WebsitePageView(page: page)
                case .about: AboutView()
                case .licenses: LicensesView()
                case .developer: DeveloperView()
                }
            }
        }
    }

    /// Every link to an article of the website opens in the app.
    private func open(_ url: URL) -> OpenURLAction.Result {
        guard isSafeLink(url.absoluteString) else { return .discarded }
        if let article = model.articles.items.find(byLink: url.absoluteString) {
            router.open(.article(article.id))
            return .handled
        }
        // Apple only allows donations outside of the app, so this page opens in Safari.
        // `path` leaves out the slash at the end, which is missing in some links.
        let isDonation = url.path == WebLink.donate.url.path
        return .systemAction(prefersInApp: url.absoluteString.hasPrefix(website) && !isDonation)
    }
}
