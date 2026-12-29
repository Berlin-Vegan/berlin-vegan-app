import Observation

private let fileName = "searches.json"

/// A short list that fits above the keyboard.
private let maxCount = 4

/// Each search has its own list, because a word for a place finds no event.
public enum SearchKind: String, Sendable { case everything, events }

/// Remembers the last searches on the device, the newest first.
@MainActor
@Observable
public final class RecentSearches {
    private var searches: [String: [String]]
    private let files: FileStore

    public init(files: FileStore) {
        self.files = files
        searches = files.readJSON(fileName) ?? [:]
    }

    public subscript(kind: SearchKind) -> [String] { searches[kind.rawValue] ?? [] }

    /// For a search that the user has finished, not for every letter.
    public func add(_ query: String, to kind: SearchKind) {
        let text = query.trimmed()
        guard !text.isEmpty else { return }
        let others = self[kind].filter { $0.simplified() != text.simplified() }
        change(kind, to: Array(([text] + others).prefix(maxCount)))
    }

    public func clear(_ kind: SearchKind) { change(kind, to: []) }

    private func change(_ kind: SearchKind, to list: [String]) {
        searches[kind.rawValue] = list
        ignoringErrors("Saving searches") { try files.writeJSON(fileName, searches) }
    }
}
