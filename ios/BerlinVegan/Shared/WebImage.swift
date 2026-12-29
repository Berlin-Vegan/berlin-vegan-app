import ImageIO
import SwiftUI

/// Loads images, makes them as small as the screen needs, and keeps them on the device.
actor ImageLoader {
    static let shared = ImageLoader()

    private let session: URLSession
    // NSCache is safe to use from several threads.
    private nonisolated(unsafe) let images = NSCache<NSString, UIImage>()
    private var loading: [String: Task<UIImage?, Never>] = [:]

    private init() {
        let configuration = URLSessionConfiguration.default
        configuration.urlCache = URLCache(memoryCapacity: 0, diskCapacity: 200_000_000)
        // The address of an image changes when somebody replaces it.
        configuration.requestCachePolicy = .returnCacheDataElseLoad
        session = URLSession(configuration: configuration)
        images.totalCostLimit = 100_000_000
    }

    /// An image that is already in memory, so it can appear without a delay.
    nonisolated func known(_ address: String, maxPixels: Int) -> UIImage? {
        images.object(forKey: key(address, maxPixels) as NSString)
    }

    func image(_ address: String, maxPixels: Int) async -> UIImage? {
        if let image = known(address, maxPixels: maxPixels) { return image }
        let key = key(address, maxPixels)
        if let task = loading[key] { return await task.value }
        let task = Task { await download(address, maxPixels: maxPixels) }
        loading[key] = task
        let image = await task.value
        loading[key] = nil
        if let image {
            let cost = Int(image.size.width * image.size.height * image.scale * image.scale * 4)
            images.setObject(image, forKey: key as NSString, cost: cost)
        }
        return image
    }

    private nonisolated func key(_ address: String, _ maxPixels: Int) -> String { "\(maxPixels) \(address)" }

    @concurrent
    private func download(_ address: String, maxPixels: Int) async -> UIImage? {
        guard let url = URL(string: address), let (data, _) = try? await session.data(from: url),
              let source = CGImageSourceCreateWithData(data as CFData, nil)
        else { return nil }
        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceShouldCacheImmediately: true,
            kCGImageSourceThumbnailMaxPixelSize: maxPixels,
        ]
        return CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary).map { UIImage(cgImage: $0) }
    }
}

/// An image from the web that fills its frame. Until it is there, the frame is gray.
struct WebImage: View {
    let url: String
    var maxPixels = 1200

    @State private var loaded: UIImage?

    var body: some View {
        Color(.placeholder)
            .overlay {
                if let image = loaded ?? ImageLoader.shared.known(url, maxPixels: maxPixels) {
                    Image(uiImage: image).resizable().scaledToFill()
                }
            }
            .clipped()
            .contentShape(.rect)
            .accessibilityHidden(true)
            .task(id: url) { loaded = await ImageLoader.shared.image(url, maxPixels: maxPixels) }
    }
}

/// The square image at the start of a row.
struct SmallImage: View {
    let url: String

    var body: some View {
        WebImage(url: url, maxPixels: 300).frame(width: 76, height: 76).clipShape(.rect(cornerRadius: 12))
    }
}
