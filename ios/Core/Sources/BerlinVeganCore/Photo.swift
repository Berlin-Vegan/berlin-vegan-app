/// The `largeURL` is for the full screen, where the user can zoom in. The `previewURL` is the one that a row shows, so it
/// can stand in until the photo is loaded.
public struct Photo: Hashable, Sendable {
    public let url: String
    public let width: Int
    public let height: Int
    public var caption: String?
    public let largeURL: String
    public let previewURL: String

    public init(
        url: String, width: Int, height: Int, caption: String? = nil, largeURL: String? = nil, previewURL: String? = nil
    ) {
        self.url = url
        self.width = width
        self.height = height
        self.caption = caption
        self.largeURL = largeURL ?? url
        self.previewURL = previewURL ?? url
    }

    public var aspectRatio: Double { Double(width) / Double(height) }
}
