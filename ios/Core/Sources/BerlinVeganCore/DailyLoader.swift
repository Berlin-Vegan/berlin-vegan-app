import Observation

/// `ready` means that the data is current, so something that is missing is really gone.
public enum LoadState: Sendable { case loading, ready, failed }

/// A list from a server and the day of its download. Without a day, a part is missing and the app tries again soon.
public struct Daily<Item: Sendable>: Sendable {
    public let loadedOn: LocalDate?
    public let items: [Item]
}

extension Daily: Equatable where Item: Equatable {}
extension Daily: Codable where Item: Codable {}

/// Downloads a list at most once a day and keeps it for the UI. It shows the stored one first.
@MainActor
@Observable
public final class DailyLoader<Item: Sendable> {
    public private(set) var items: [Item] = []
    public private(set) var state = LoadState.loading

    @ObservationIgnored private var loadedOn: LocalDate?
    @ObservationIgnored private var hasReadStored = false
    @ObservationIgnored private var isLoading = false
    private let now: @MainActor () -> LocalDateTime
    private let stored: @Sendable () async -> Daily<Item>?
    private let download: @Sendable (LocalDateTime) async throws -> Daily<Item>

    public init(
        now: @escaping @MainActor () -> LocalDateTime = { berlinTime() },
        stored: @escaping @Sendable () async -> Daily<Item>?,
        download: @escaping @Sendable (LocalDateTime) async throws -> Daily<Item>
    ) {
        self.now = now
        self.stored = stored
        self.download = download
    }

    /// Downloads the list again on the next day, after a failure, if a part is missing or with `force`.
    public func load(force: Bool = false) async {
        guard !isLoading else { return }
        isLoading = true
        defer { isLoading = false }

        if !hasReadStored {
            hasReadStored = true
            if let daily = await stored() { show(daily) }
        }
        guard force || state == .failed || loadedOn != now().date else {
            state = .ready
            return
        }
        state = .loading
        let time = now()
        if let daily = await awaitIgnoringErrors("Downloading a list", { try await download(time) }) {
            show(daily)
            state = .ready
        } else {
            state = .failed
        }
    }

    private func show(_ daily: Daily<Item>) {
        items = daily.items
        loadedOn = daily.loadedOn
    }
}
