import Foundation
import SQLite3

/// Qt names the file after the MD5 hash of the database name "BerlinVeganDB".
private let databaseName = "a8549d5a3c6d3773f50b581a528f7587.sqlite"

/// The IDs of the favorites that version 3, the app with Qt, left in "Application Support". Qt puts the database into
/// folders with the names of the organization and the app. These depend on the build, so this looks for the file.
public func favoritesOfOldApp(in directory: URL) -> Set<String> {
    let dateKey = URLResourceKey.contentModificationDateKey
    let files = FileManager.default.enumerator(at: directory, includingPropertiesForKeys: [dateKey])
    let databases = (files?.compactMap { $0 as? URL } ?? []).filter { $0.lastPathComponent == databaseName }
    // If versions of the old app had different names, the last one that the user had counts.
    let newest = databases.max { first, second in
        let dates = [first, second].map { try? $0.resourceValues(forKeys: [dateKey]).contentModificationDate }
        return (dates[0] ?? .distantPast) < (dates[1] ?? .distantPast)
    }
    guard let newest else { return [] }
    return ignoringErrors("Reading the favorites of the old app") { try readFavorites(newest) } ?? []
}

private func readFavorites(_ file: URL) throws -> Set<String> {
    var database: OpaquePointer?
    var query: OpaquePointer?
    defer {
        sqlite3_finalize(query)
        sqlite3_close(database)
    }
    func check(_ result: Int32, _ expected: Int32 = SQLITE_OK) throws {
        guard result == expected else { throw AppError(String(cString: sqlite3_errmsg(database))) }
    }
    // Writable, so that SQLite can finish a change that the old app did not.
    try check(sqlite3_open_v2(file.path(percentEncoded: false), &database, SQLITE_OPEN_READWRITE, nil))
    let sql = "SELECT favorite_id FROM BerlinVegan WHERE favorite_id IS NOT NULL"
    try check(sqlite3_prepare_v2(database, sql, -1, &query, nil))

    var favorites: Set<String> = []
    var result = sqlite3_step(query)
    while result == SQLITE_ROW {
        if let text = sqlite3_column_text(query, 0) { favorites.insert(String(cString: text)) }
        result = sqlite3_step(query)
    }
    try check(result, SQLITE_DONE)
    return favorites
}
