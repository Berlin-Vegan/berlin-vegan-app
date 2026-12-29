import BerlinVeganCore
import SwiftUI

/// From the page about the Stammtisch on the website.
let stammtischPhoto = Photo(
    url: "\(website)/wp-content/uploads/2014/03/Berlin-Vegan-Stammtisch-2017-768x1024.jpg", width: 768, height: 1024
)

/// Shows only the time, or also the day if no heading above the row names it.
struct EventRow: View {
    let event: Event
    var showsDay = false

    @Environment(AppModel.self) private var model
    @Environment(\.dynamicTypeSize) private var textSize

    var body: some View {
        // The regular meeting of Berlin-Vegan itself stands out from all other events.
        if event.isOwnStammtisch {
            VStack(alignment: .leading, spacing: 10) {
                HStack(alignment: .top, spacing: 12) {
                    SmallImage(url: stammtischPhoto.url)
                    VStack(alignment: .leading, spacing: 4) {
                        Badge(text: .stammtischLabel)
                        summary
                    }
                }
                Text(.stammtischText).font(.subheadline)
            }
            .padding(.vertical, 4)
        } else {
            summary.padding(.vertical, 2)
        }
    }

    private var summary: some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(event.title).font(.headline)
            HStack(spacing: 6) {
                Text(time).foregroundStyle(.tint)
                // Most events have none, so there is little more to see on their page.
                if event.description != nil {
                    Image(systemName: "text.alignleft")
                        .foregroundStyle(Color(.muted))
                        .accessibilityLabel(.eventHasDescription)
                }
            }
            if let location = event.location {
                Text(location).lineLimit(textSize.isAccessibilitySize ? nil : 1).foregroundStyle(Color(.muted))
            }
        }
        .font(.subheadline)
    }

    private var time: String {
        let today = model.today
        let time = event.timeText(today: today)
        guard showsDay else { return time }
        // An event that has already started is listed under today.
        let day = max(event.start.date, today)
        let dayText = day == today ? String(localized: .todayShort) : day.textWithWeekday(today: today)
        return "\(dayText) · \(time)"
    }
}
