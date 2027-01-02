import OSLog

let logSubsystem = "org.berlin-vegan"
let logger = Logger(subsystem: logSubsystem, category: "core")

/// Something went wrong that the app cannot repair, but the user can try again.
struct AppError: Error, CustomStringConvertible {
    let description: String

    init(_ description: String) {
        self.description = description
    }
}

/// Returns nil and writes a log line if `block` fails. `action` says what the app was doing.
func ignoringErrors<T>(_ action: String, _ block: () throws -> T?) -> T? {
    do {
        return try block()
    } catch {
        logger.error("\(action, privacy: .public) failed: \(error, privacy: .public)")
        return nil
    }
}

nonisolated(nonsending) func awaitIgnoringErrors<T: Sendable>(_ action: String, _ block: () async throws -> T?) async
    -> T?
{
    do {
        return try await block()
    } catch {
        logger.error("\(action, privacy: .public) failed: \(error, privacy: .public)")
        return nil
    }
}
