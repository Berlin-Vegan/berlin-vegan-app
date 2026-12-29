import BerlinVeganCore
import SwiftUI

extension AttributedString {
    init(_ text: FormattedText) {
        self.init()
        for part in text.parts {
            var piece = AttributedString(part.text)
            var intent: InlinePresentationIntent = []
            if part.format.isBold { intent.insert(.stronglyEmphasized) }
            if part.format.isItalic { intent.insert(.emphasized) }
            if part.format.isStruckThrough { intent.insert(.strikethrough) }
            if !intent.isEmpty { piece.inlinePresentationIntent = intent }
            piece.link = part.format.link.flatMap { URL(string: $0) }
            append(piece)
        }
    }
}
