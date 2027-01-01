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
            Tab(.tabHome, systemImage: "house", value: .home) { SectionPages(section: .home) { HomeView() } }
            Tab(.tabMap, systemImage: "map", value: .map) { SectionPages(section: .map) { MapView() } }
            Tab(.tabEvents, systemImage: "calendar", value: .events) { SectionPages(section: .events) { EventsView() } }
            Tab(.tabMagazine, systemImage: "book", value: .magazine) {
                SectionPages(section: .magazine) { MagazineView() }
            }
            Tab(.tabMore, systemImage: "ellipsis", value: .more) { SectionPages(section: .more) { MoreView() } }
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

/// The first page of a section and all pages that open on top of it.
private struct SectionPages<Content: View>: View {
    let section: AppSection
    @ViewBuilder let content: Content

    @Environment(Router.self) private var router
    /// Of its own for each section, because the start page and the magazine show the same articles.
    @Namespace private var zoom

    var body: some View {
        @Bindable var router = router
        NavigationStack(path: $router[path: section]) {
            content.navigationDestination(for: Route.self) { route in
                switch route {
                case .place(let id): PlaceView(id: id).zooms(from: route)
                case .event(let id): EventView(id: id)
                case .article(let id): ArticleView(id: id).zooms(from: route)
                case .websitePage(let page): WebsitePageView(page: page)
                case .about: AboutView()
                case .licenses: LicensesView()
                case .developer: DeveloperView()
                }
            }
        }
        .keepsColorsCurrent(of: .tabBar)
        .environment(\.pageZoom, zoom)
    }
}

extension EnvironmentValues {
    @Entry fileprivate var pageZoom: Namespace.ID?
}

extension View {
    /// The page of the `route` grows out of this view if it has `zooms(from:)`. All other pages slide in from the side.
    func zooms(to route: Route) -> some View { modifier(ZoomSource(route: route)) }

    /// This page grows out of the view with `zooms(to:)`.
    func zooms(from route: Route) -> some View { modifier(ZoomTarget(route: route)) }
}

private struct ZoomSource: ViewModifier {
    let route: Route

    @Environment(\.pageZoom) private var zoom
    @Namespace private var noZoom

    func body(content: Content) -> some View { content.matchedTransitionSource(id: route, in: zoom ?? noZoom) }
}

private struct ZoomTarget: ViewModifier {
    let route: Route

    @Environment(\.pageZoom) private var zoom
    @Namespace private var noZoom

    func body(content: Content) -> some View {
        content.navigationTransition(.zoom(sourceID: route, in: zoom ?? noZoom))
    }
}
