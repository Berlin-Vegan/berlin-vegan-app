import Foundation
@testable import BerlinVeganCore

/// A new, empty directory.
func temporaryFileStore() -> FileStore {
    FileStore(directory: FileManager.default.temporaryDirectory.appending(path: "berlin-vegan-test-\(UUID())"))
}

/// Reads a file in the folder `testdata`, which the tests of the Android app read too.
func testData<T: Decodable>(_ name: String) throws -> T {
    // This file is in ios/Core/Tests/BerlinVeganCoreTests.
    let project = (0..<5).reduce(URL(filePath: #filePath)) { url, _ in url.deletingLastPathComponent() }
    return try JSONDecoder().decode(T.self, from: Data(contentsOf: project.appending(path: "testdata/\(name)")))
}

struct Answer {
    var status = 200
    var headers: [String: String] = [:]
    var text = ""
}

/// Answers requests without a connection and remembers them. Tests can change the variables between two requests.
actor FakeServer {
    private let answer: @Sendable (URLRequest, Set<String>) -> Answer
    private(set) var requests: [URLRequest] = []
    private var flags: Set<String> = []

    init(_ answer: @escaping @Sendable (URLRequest, Set<String>) -> Answer) {
        self.answer = answer
    }

    nonisolated var client: HTTPClient { HTTPClient { try await self.respond(to: $0) } }

    /// The answers can depend on these, for example "offline".
    func set(_ flags: String...) { self.flags = Set(flags) }

    func forgetRequests() { requests = [] }

    private func respond(to request: URLRequest) throws -> (Data, URLResponse) {
        requests.append(request)
        let answer = answer(request, flags)
        let response = HTTPURLResponse(
            url: request.url!, statusCode: answer.status, httpVersion: nil, headerFields: answer.headers
        )!
        return (Data(answer.text.utf8), response)
    }
}

extension URLRequest {
    func parameter(_ name: String) -> String? {
        URLComponents(url: url!, resolvingAgainstBaseURL: false)?.queryItems?.first { $0.name == name }?.value
    }
}
