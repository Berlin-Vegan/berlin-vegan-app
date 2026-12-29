import BerlinVeganCore
import SwiftUI

/// One day of the month or of the row above the list. The color and the dots show how many events it has.
struct DayCell: View {
    let day: LocalDate
    let today: LocalDate
    let isSelected: Bool
    let eventCount: Int
    var label: String?
    var emptyColor = Color.clear

    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.isEnabled) private var isEnabled

    /// The limits are the same as in the Android app. Each level adds a dot and a stronger color.
    private var level: Int { !isEnabled ? 0 : [1, 3, 5, 7].count { eventCount >= $0 } }

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 12)
        VStack(spacing: 4) {
            if let label { Text(label).font(.caption2).lineLimit(1) }
            Text("\(day.day)").fontWeight(day == today ? .bold : .regular)
            HStack(spacing: 2) {
                ForEach(0..<level, id: \.self) { _ in Circle().frame(width: 5, height: 5) }
            }
            .frame(height: 5)
        }
        .foregroundStyle(textColor)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(background, in: shape)
        .overlay { if day == today && !isSelected { shape.strokeBorder(textColor, lineWidth: 2) } }
        .padding(1)
        .contentShape(.rect)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(Text(.dayWithEvents(day.textWithWeekday(today: today), eventCount)))
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private var background: Color {
        if isSelected { return .accentColor }
        return level == 0 ? emptyColor : Color("Events\(level)")
    }

    private var textColor: Color {
        if isSelected { return Color(.onAccent) }
        if !isEnabled { return Color(.muted).opacity(0.5) }
        // The strongest color of the dark mode is too light for light text.
        return level == 4 && colorScheme == .dark ? Color(.page) : .primary
    }
}
