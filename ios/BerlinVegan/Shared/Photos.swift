import BerlinVeganCore
import SwiftUI

/// The photos of a page and the one that the user looks at on the full screen.
struct PhotoSelection: Identifiable {
    let photos: [Photo]
    let first: Int

    var id: Int { first }
}

extension EnvironmentValues {
    /// Connects the photos of a page with the full screen, so a photo can grow out of its place.
    @Entry fileprivate var photoTransition: Namespace.ID?
}

extension View {
    /// Shows the selected photo of this page on the full screen.
    func photoViewer(_ selection: Binding<PhotoSelection?>) -> some View {
        modifier(PhotoViewerModifier(selection: selection))
    }
}

private struct PhotoViewerModifier: ViewModifier {
    @Binding var selection: PhotoSelection?
    @Namespace private var transition

    func body(content: Content) -> some View {
        content
            .environment(\.photoTransition, transition)
            .fullScreenCover(item: $selection) { PhotoViewer(selection: $0, transition: transition) }
    }
}

/// A photo in its own shape. A tap shows it on the full screen.
struct PhotoButton: View {
    let photos: [Photo]
    let index: Int
    var aspectRatio: Double?
    @Binding var selection: PhotoSelection?

    @Environment(\.photoTransition) private var transition
    @Namespace private var noTransition

    var body: some View {
        Button { selection = PhotoSelection(photos: photos, first: index) } label: {
            WebImage(url: photos[index].url)
                .aspectRatio(aspectRatio ?? photos[index].aspectRatio, contentMode: .fit)
                .clipShape(.rect(cornerRadius: 16))
        }
        .buttonStyle(.plain)
        .matchedTransitionSource(id: index, in: transition ?? noTransition)
        .accessibilityLabel(Text(.photoDescription(index + 1, photos.count)))
        .accessibilityIdentifier("photo")
    }
}

/// Photos next to each other that move sideways.
struct PhotoRow: View {
    let photos: [Photo]
    let indices: Range<Int>
    @Binding var selection: PhotoSelection?

    var body: some View {
        ScrollView(.horizontal) {
            HStack(alignment: .top, spacing: 10) {
                ForEach(indices, id: \.self) { index in
                    PhotoButton(photos: photos, index: index, selection: $selection).frame(height: 160)
                }
            }
            .scrollTargetLayout()
        }
        .scrollIndicators(.hidden)
        .scrollTargetBehavior(.viewAligned)
    }
}

/// Shows the photos on the full screen. The user can swipe between them and zoom in.
private struct PhotoViewer: View {
    let selection: PhotoSelection
    let transition: Namespace.ID

    @Environment(\.dismiss) private var dismiss
    @State private var index: Int

    init(selection: PhotoSelection, transition: Namespace.ID) {
        self.selection = selection
        self.transition = transition
        _index = State(initialValue: selection.first)
    }

    var body: some View {
        NavigationStack {
            TabView(selection: $index) {
                ForEach(selection.photos.indices, id: \.self) { index in
                    ZoomableImage(url: selection.photos[index].largeURL)
                        .ignoresSafeArea()
                        .accessibilityLabel(Text(.photoDescription(index + 1, selection.photos.count)))
                        .tag(index)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            .ignoresSafeArea()
            .background(.black, ignoresSafeAreaEdges: .all)
            .safeAreaInset(edge: .bottom) {
                if let caption = selection.photos[index].caption {
                    Text(caption).font(.footnote).padding(12).glassEffect(in: .rect(cornerRadius: 16)).padding()
                }
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(role: .close) { dismiss() }.accessibilityLabel(.closePhoto)
                }
                if selection.photos.count > 1 {
                    ToolbarItem(placement: .principal) {
                        Text(verbatim: "\(index + 1) / \(selection.photos.count)").monospacedDigit()
                    }
                }
            }
        }
        // It shrinks back to the photo that the user looked at last.
        .navigationTransition(.zoom(sourceID: index, in: transition))
        .preferredColorScheme(.dark)
    }
}

/// An image with the usual gestures to zoom, which only UIKit has.
private struct ZoomableImage: UIViewRepresentable {
    let url: String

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

        context.coordinator.loading = Task { [url, weak image] in
            image?.image = await ImageLoader.shared.image(url, maxPixels: 3000)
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
            if view.zoomScale > 1 { return view.setZoomScale(1, animated: true) }
            let point = gesture.location(in: imageView)
            let size = CGSize(width: view.bounds.width / 2.5, height: view.bounds.height / 2.5)
            let origin = CGPoint(x: point.x - size.width / 2, y: point.y - size.height / 2)
            view.zoom(to: CGRect(origin: origin, size: size), animated: true)
        }
    }
}
