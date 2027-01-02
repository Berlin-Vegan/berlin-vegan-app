import AVFoundation
import BerlinVeganCore
import SwiftUI

/// The photos on a page. Opens them on the full screen, where each one grows out of its place and shrinks back into it.
///
/// UIKit does this, because the zoom of SwiftUI cannot say where the photo is on the full screen. The photo would be
/// visible twice while the screen grows.
private final class PagePhotos {
    private let views = NSMapTable<NSNumber, UIView>.strongToWeakObjects()

    func add(_ view: UIView, at index: Int) { views.setObject(view, forKey: index as NSNumber) }

    func open(_ photos: [Photo], at index: Int) {
        let page = sequence(first: views.object(forKey: index as NSNumber) as UIResponder?) { $0?.next }
            .lazy.compactMap { $0 as? UIViewController }.first
        guard let page, page.presentedViewController == nil else { return }

        let shown = ShownPhoto(index: index)
        let viewer = UIHostingController(
            rootView: PhotoViewer(photos: photos, shown: shown).environment(\.locale, AppLanguage.shared.locale)
        )
        viewer.modalPresentationStyle = .fullScreen
        viewer.overrideUserInterfaceStyle = .dark
        let options = UIViewController.Transition.ZoomOptions()
        options.alignmentRectProvider = { context in
            let screen = context.zoomedViewController.view.bounds
            let shape = CGSize(width: photos[shown.index].aspectRatio, height: 1)
            let photo = AVMakeRect(aspectRatio: shape, insideRect: screen)
            // The page may only show the middle of the photo.
            return AVMakeRect(aspectRatio: context.sourceView.bounds.size, insideRect: photo)
        }
        // It shrinks back to the photo that the user looked at last, unless the page has scrolled too far away from it.
        viewer.preferredTransition = .zoom(options: options) { [views] _ in
            let view = views.object(forKey: shown.index as NSNumber)
            return view?.window == nil ? nil : view
        }
        page.present(viewer, animated: true)
    }
}

@Observable
private final class ShownPhoto {
    var index: Int

    init(index: Int) { self.index = index }
}

extension EnvironmentValues {
    @Entry fileprivate var pagePhotos: PagePhotos?
}

extension View {
    /// Lets the photos of this page open on the full screen.
    func photoViewer() -> some View { modifier(PhotoViewerModifier()) }
}

private struct PhotoViewerModifier: ViewModifier {
    @State private var photos = PagePhotos()

    func body(content: Content) -> some View { content.environment(\.pagePhotos, photos) }
}

/// A photo in its own shape. A tap shows it on the full screen.
struct PhotoButton: View {
    let photos: [Photo]
    let index: Int
    var aspectRatio: Double?

    @Environment(\.pagePhotos) private var pagePhotos
    @State private var loaded: UIImage?

    var body: some View {
        let url = photos[index].url
        let loader = ImageLoader.shared
        let image =
            loaded ?? loader.known(url, maxPixels: ImageLoader.pagePixels)
            ?? loader.known(photos[index].previewURL, maxPixels: ImageLoader.rowPixels)
        Button {
            pagePhotos?.open(photos, at: index)
        } label: {
            PagePhoto(image: image) {
                pagePhotos?.add($0, at: index)
            }
            .aspectRatio(aspectRatio ?? photos[index].aspectRatio, contentMode: .fit)
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
        .task(id: url) { loaded = await loader.image(url, maxPixels: ImageLoader.pagePixels) }
        .accessibilityLabel(Text(.photoDescription(index + 1, photos.count)))
        // The system takes the start of a `PageHeader` for a heading.
        .accessibilityRemoveTraits(.isHeader)
        .accessibilityIdentifier("photo")
    }
}

/// Like `WebImage`, but as a view of UIKit, so the full screen can grow out of it.
private struct PagePhoto: UIViewRepresentable {
    let image: UIImage?
    let onUpdate: (UIView) -> Void

    func makeUIView(context: Context) -> UIImageView {
        let view = UIImageView()
        view.contentMode = .scaleAspectFill
        view.clipsToBounds = true
        view.backgroundColor = UIColor(resource: .placeholder)
        view.layer.cornerRadius = 16
        view.layer.cornerCurve = .continuous
        return view
    }

    func updateUIView(_ view: UIImageView, context: Context) {
        view.image = image
        onUpdate(view)
    }

    func sizeThatFits(_ proposal: ProposedViewSize, uiView: UIImageView, context: Context) -> CGSize? {
        proposal.replacingUnspecifiedDimensions()
    }
}

/// Photos next to each other that move sideways. Some articles have more than 40, so each one loads when it gets near.
struct PhotoRow: View {
    private static let height: CGFloat = 160

    let photos: [Photo]
    let indices: Range<Int>

    var body: some View {
        ScrollView(.horizontal) {
            LazyHStack(spacing: 10) {
                ForEach(indices, id: \.self) { index in
                    PhotoButton(photos: photos, index: index).frame(height: Self.height)
                }
            }
            .scrollTargetLayout()
        }
        .frame(height: Self.height)
        .scrollIndicators(.hidden)
        .scrollTargetBehavior(.viewAligned)
    }
}

/// Shows the photos on the full screen. The user can swipe between them and zoom in.
private struct PhotoViewer: View {
    let photos: [Photo]
    @Bindable var shown: ShownPhoto

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            TabView(selection: $shown.index) {
                ForEach(photos.indices, id: \.self) { index in
                    ZoomableImage(photo: photos[index])
                        .ignoresSafeArea()
                        .accessibilityLabel(Text(.photoDescription(index + 1, photos.count)))
                        .tag(index)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            .ignoresSafeArea()
            .background(.black, ignoresSafeAreaEdges: .all)
            .safeAreaInset(edge: .bottom) {
                if let caption = photos[shown.index].caption {
                    Text(caption).font(.footnote).padding(12).glassEffect(in: .rect(cornerRadius: 16)).padding()
                }
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(role: .close) { dismiss() }.accessibilityLabel(.closePhoto)
                }
                if photos.count > 1 {
                    ToolbarItem(placement: .principal) {
                        Text(verbatim: "\(shown.index + 1) / \(photos.count)").monospacedDigit()
                    }
                }
            }
        }
    }
}

/// An image with the usual gestures to zoom, which only UIKit has.
private struct ZoomableImage: UIViewRepresentable {
    let photo: Photo

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> UIScrollView {
        let view = UIScrollView()
        view.delegate = context.coordinator
        view.maximumZoomScale = 5
        view.showsVerticalScrollIndicator = false
        view.showsHorizontalScrollIndicator = false
        view.contentInsetAdjustmentBehavior = .never
        view.isAccessibilityElement = true
        view.accessibilityTraits = .image

        let image = context.coordinator.imageView
        image.contentMode = .scaleAspectFit
        image.frame = view.bounds
        image.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(image)

        let doubleTap = UITapGestureRecognizer(
            target: context.coordinator, action: #selector(Coordinator.zoom(_:))
        )
        doubleTap.numberOfTapsRequired = 2
        view.addGestureRecognizer(doubleTap)

        // The photo from the page is there at once. The sharp one replaces it as soon as it is loaded.
        image.image = ImageLoader.shared.known(photo.url, maxPixels: ImageLoader.pagePixels)
        context.coordinator.loading = Task { [url = photo.largeURL, weak image] in
            if let large = await ImageLoader.shared.image(url, maxPixels: 3000) { image?.image = large }
        }
        return view
    }

    func updateUIView(_ view: UIScrollView, context: Context) {}

    static func dismantleUIView(_ view: UIScrollView, coordinator: Coordinator) { coordinator.loading?.cancel() }

    final class Coordinator: NSObject, UIScrollViewDelegate {
        let imageView = UIImageView()
        var loading: Task<Void, Never>?

        func viewForZooming(in scrollView: UIScrollView) -> UIView? { imageView }

        @objc func zoom(_ gesture: UITapGestureRecognizer) {
            guard let view = gesture.view as? UIScrollView else { return }
            let isAnimated = !UIAccessibility.isReduceMotionEnabled
            if view.zoomScale > 1 { return view.setZoomScale(1, animated: isAnimated) }
            let point = gesture.location(in: imageView)
            let size = CGSize(width: view.bounds.width / 2.5, height: view.bounds.height / 2.5)
            let origin = CGPoint(x: point.x - size.width / 2, y: point.y - size.height / 2)
            view.zoom(to: CGRect(origin: origin, size: size), animated: isAnimated)
        }
    }
}
