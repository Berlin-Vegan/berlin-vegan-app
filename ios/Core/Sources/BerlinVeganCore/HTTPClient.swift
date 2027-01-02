import Foundation

/// Sends requests to the web. Tests use their own answers.
public struct HTTPClient: Sendable {
    typealias Response = (data: Data, http: HTTPURLResponse)

    private let answer: @Sendable (URLRequest) async throws -> (Data, URLResponse)

    public init(answer: @escaping @Sendable (URLRequest) async throws -> (Data, URLResponse)) {
        self.answer = answer
    }

    /// The app keeps its own copies, so there is no cache.
    public static func live() -> HTTPClient {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.urlCache = nil
        // Google sends one with the calendar.
        configuration.httpCookieStorage = nil
        let session = URLSession(configuration: configuration)
        return HTTPClient { try await session.data(for: $0) }
    }

    /// Does not check the status.
    func send(_ address: String, headers: [String: String] = [:]) async throws -> Response {
        guard let url = URL(string: address) else { throw AppError("Not an address: \(address)") }
        var request = URLRequest(url: url)
        for (name, value) in headers { request.setValue(value, forHTTPHeaderField: name) }
        let (data, response) = try await answer(request)
        guard let http = response as? HTTPURLResponse else { throw AppError("\(address): no HTTP") }
        return (data, http)
    }

    /// Fails if the server reports an error.
    func get(_ address: String) async throws -> Response {
        let response = try await send(address)
        try response.http.checkSuccess()
        return response
    }
}

extension HTTPURLResponse {
    func checkSuccess() throws {
        guard 200..<300 ~= statusCode else { throw AppError("\(url?.absoluteString ?? ""): \(statusCode)") }
    }
}
