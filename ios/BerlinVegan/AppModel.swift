import BerlinVeganCore
import SwiftUI

/// Everything that the pages share.
@Observable
final class AppModel {
    let places: PlacesModel
    let events: DailyLoader<Event>
    let articles: DailyLoader<Article>
    let articlesRepository: ArticlesRepository
    let searches: RecentSearches
    let location = LocationModel()
    let developer = DeveloperOptions()

    private var time = berlinTime()

    /// The time in Berlin, which decides what is open.
    var now: LocalDateTime { developer.date(for: time) }
    var today: LocalDate { now.date }
    var isNight: Bool { developer.isNight(at: now) }

    /// Places, events and articles, for pages that show all of them.
    var parts: [(state: LoadState, isEmpty: Bool)] {
        [
            (places.loadState, places.state.places.isEmpty),
            (events.state, events.items.isEmpty),
            (articles.state, articles.items.isEmpty),
        ]
    }

    init() {
        let directory = URL.applicationSupportDirectory
        let userData = FileStore(directory: directory.appending(path: "user"))
        let downloads = FileStore(directory: directory.appending(path: "downloads"), isInBackup: false)
        let client = HTTPClient.live()

        places = PlacesModel(
            repository: PlacesRepository(files: downloads, client: client),
            favorites: FavoritesRepository(files: userData) { favoritesOfOldApp(in: directory) }
        )
        let eventsRepository = EventsRepository(files: downloads, client: client)
        events = DailyLoader(stored: eventsRepository.storedEvents, download: eventsRepository.loadEvents)
        let articlesRepository = ArticlesRepository(files: downloads, client: client)
        articles = DailyLoader(stored: articlesRepository.storedArticles, download: articlesRepository.loadArticles)
        self.articlesRepository = articlesRepository
        searches = RecentSearches(files: userData)
    }

    /// The places always look for changes. The events and articles do so once a day, or with `force`.
    func load(force: Bool = false) async {
        async let places: Void = places.load()
        async let events: Void = events.load(force: force)
        async let articles: Void = articles.load(force: force)
        _ = await (places, events, articles)
    }

    /// Updates the time at the start of every minute, until the task is canceled.
    func keepTime() async {
        while !Task.isCancelled {
            time = berlinTime()
            try? await Task.sleep(for: .seconds(60 - time.time.second))
        }
    }
}
