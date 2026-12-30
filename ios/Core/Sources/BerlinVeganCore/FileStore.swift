import Foundation

/// Small text files of the app in one directory.
public struct FileStore: Sendable {
    private let directory: URL
    private let isInBackup: Bool

    /// Data that the app can download again does not belong into the backup of the device.
    public init(directory: URL, isInBackup: Bool = true) {
        self.directory = directory
        self.isInBackup = isInBackup
    }

    /// Returns nil if there is no such file.
    func read(_ name: String) throws -> Data? {
        do {
            return try Data(contentsOf: directory.appending(path: name))
        } catch CocoaError.fileReadNoSuchFile {
            return nil
        }
    }

    /// Replaces the file in one step, so a crash cannot leave half of it behind.
    func write(_ name: String, _ data: Data) throws {
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        if !isInBackup {
            var directory = directory
            var values = URLResourceValues()
            values.isExcludedFromBackup = true
            try directory.setResourceValues(values)
        }
        try data.write(to: directory.appending(path: name), options: .atomic)
    }

    /// Nil if the file is missing or damaged.
    func readJSON<T: Decodable>(_ name: String) -> T? {
        ignoringErrors("Reading \(name)") { try read(name).map { try JSONDecoder().decode(T.self, from: $0) } }
    }

    func writeJSON(_ name: String, _ value: some Encodable) throws {
        try write(name, JSONEncoder().encode(value))
    }

    /// The first line of the file is its version, the rest is the content. Nil if there is no such file.
    func readVersioned(_ name: String) throws -> (version: String, content: Data)? {
        guard let data = try read(name), let end = data.firstIndex(of: UInt8(ascii: "\n")) else { return nil }
        return (String(decoding: data[..<end], as: UTF8.self), Data(data[(end + 1)...]))
    }

    func writeVersioned(_ name: String, version: String, _ content: Data) throws {
        try write(name, Data("\(version)\n".utf8) + content)
    }
}
