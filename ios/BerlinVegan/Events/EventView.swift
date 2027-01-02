import BerlinVeganCore
import EventKitUI
import SwiftUI

/// Everything the calendar knows about one event.
struct EventView: View {
    let id: Event.ID

    @Environment(AppModel.self) private var model

    var body: some View {
        if let event = model.events.items.first(where: { $0.id == id }) {
            // Only the row of the Stammtisch has a photo. The pages of all other events slide in.
            if event.isOwnStammtisch {
                EventDetails(event: event).zooms(from: .event(id))
            } else {
                EventDetails(event: event)
            }
        } else {
            MissingContent(state: model.events.state, message: .eventsLoadFailed) { await model.events.load() }
        }
    }
}

private struct EventDetails: View {
    let event: Event

    @Environment(AppModel.self) private var model
    @State private var addsToCalendar = false

    var body: some View {
        PageList {
            PageHeader {
                if event.isOwnStammtisch {
                    PhotoButton(photos: [stammtischPhoto], index: 0, aspectRatio: 4 / 3)
                }
                VStack(alignment: .leading, spacing: 8) {
                    if event.isOwnStammtisch { Badge(text: .stammtischLabel) }
                    Text(event.title).font(.title.bold()).accessibilityAddTraits(.isHeader)
                }
                actions
            }
            Section {
                VStack(alignment: .leading, spacing: 2) {
                    Text(event.start.date.textWithWeekday(today: model.today))
                    Text(event.timeText(today: model.today)).foregroundStyle(Color(.muted))
                }
            } header: {
                GroupHeader(title: .eventTime)
            }
            if let location = event.location {
                Section {
                    Text(location).textSelection(.enabled)
                } header: {
                    GroupHeader(title: .eventLocation)
                }
            }
            if let address = event.websitePage, let url = safeURL(address) {
                Section {
                    Link(address, destination: url)
                } header: {
                    GroupHeader(title: .eventOrganizer)
                }
            }
            if let description = event.description {
                Section { Text(AttributedString(FormattedText(linking: description))).textSelection(.enabled) }
            }
        }
        .navigationBarTitleDisplayMode(.inline)
        .photoViewer()
        .sheet(isPresented: $addsToCalendar) { NewCalendarEntry(event: event).ignoresSafeArea() }
    }

    private var actions: some View {
        ActionButtons {
            if let location = event.location {
                RouteButton(link: routeLink(to: location))
            }
            LinkButton(title: .actionFacebookEvent, icon: "person.2", address: event.facebookPage)
            ActionButton(title: .actionAddToCalendar, icon: "calendar.badge.plus") { addsToCalendar = true }
        }
    }
}

/// The page of the system for a new entry. It runs outside of the app, so it needs no permission.
private struct NewCalendarEntry: UIViewControllerRepresentable {
    let event: Event

    @Environment(\.dismiss) private var dismiss

    func makeCoordinator() -> Coordinator { Coordinator(onDone: { dismiss() }) }

    func makeUIViewController(context: Context) -> EKEventEditViewController {
        let store = EKEventStore()
        let entry = EKEvent(eventStore: store)
        entry.title = event.title
        entry.location = event.location
        entry.notes = event.calendarText
        entry.isAllDay = event.isAllDay
        if event.isAllDay {
            // Days without a time zone. The last one is part of the entry.
            entry.startDate = event.start.instant(in: .current)
            entry.endDate = event.lastDay.at(.midnight).instant(in: .current)
        } else {
            entry.timeZone = .berlin
            entry.startDate = event.start.instant(in: .berlin)
            entry.endDate = event.end.instant(in: .berlin)
        }
        let controller = EKEventEditViewController()
        controller.eventStore = store
        controller.event = entry
        controller.editViewDelegate = context.coordinator
        return controller
    }

    func updateUIViewController(_ controller: EKEventEditViewController, context: Context) {}

    final class Coordinator: NSObject, EKEventEditViewDelegate {
        private let onDone: () -> Void

        init(onDone: @escaping () -> Void) { self.onDone = onDone }

        func eventEditViewController(
            _ controller: EKEventEditViewController, didCompleteWith action: EKEventEditViewAction
        ) { onDone() }
    }
}
