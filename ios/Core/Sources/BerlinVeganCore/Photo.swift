/// The `largeURL` is for the full screen, where the user can zoom in.
public struct Photo: Hashable, Sendable {
    public let url: String
    public let width: Int
    public let height: Int
    public var caption: String?
    public let largeURL: String

    public init(url: String, width: Int, height: Int, caption: String? = nil, largeURL: String? = nil) {
        self.url = url
        self.width = width
        self.height = height
        self.caption = caption
        self.largeURL = largeURL ?? url
    }

    public var aspectRatio: Double { Double(width) / Double(height) }
}
