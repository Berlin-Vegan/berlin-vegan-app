import SwiftUI

/// Puts the views next to each other and starts a new row when there is no more space.
struct FlowLayout: Layout {
    var spacing = 10.0
    var rowSpacing = 10.0

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let frames = frames(of: subviews, width: proposal.width ?? .infinity)
        return CGSize(width: frames.map(\.maxX).max() ?? 0, height: frames.map(\.maxY).max() ?? 0)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        for (view, frame) in zip(subviews, frames(of: subviews, width: bounds.width)) {
            let origin = CGPoint(x: bounds.minX + frame.minX, y: bounds.minY + frame.minY)
            view.place(at: origin, proposal: ProposedViewSize(frame.size))
        }
    }

    private func frames(of subviews: Subviews, width: CGFloat) -> [CGRect] {
        var position = CGPoint.zero
        var rowHeight = 0.0
        return subviews.map { view in
            // Very large text needs more than one line.
            let size = view.sizeThatFits(ProposedViewSize(width: width, height: nil))
            if position.x > 0 && position.x + size.width > width {
                position = CGPoint(x: 0, y: position.y + rowHeight + rowSpacing)
                rowHeight = 0
            }
            defer {
                position.x += size.width + spacing
                rowHeight = max(rowHeight, size.height)
            }
            return CGRect(origin: position, size: size)
        }
    }
}
