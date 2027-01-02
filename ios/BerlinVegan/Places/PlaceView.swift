import BerlinVeganCore
import SwiftUI

/// Everything the source knows about one place.
struct PlaceView: View {
    let id: Place.ID

    @Environment(AppModel.self) private var model

    var body: some View {
        if let place = model.places.place(id) {
            PlaceDetails(place: place).toolbar { FavoriteButton(id: id) }
        } else {
            MissingContent(state: model.places.loadState, message: .placesLoadFailed, onRetry: model.places.load)
        }
    }
}

/// The page shows these with a text or an icon of their own.
private let featuresWithIcon: Set<PlaceFeature> = [.wheelchairAccessible, .accessibleToilet, .outdoorSeats]

private struct PlaceDetails: View {
    let place: Place

    @Environment(AppModel.self) private var model

    var body: some View {
        PageList {
            PageHeader {
                if !place.photos.isEmpty {
                    PhotoButton(photos: place.photos, index: 0, aspectRatio: 4 / 3)
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text(place.name).font(.title.bold()).accessibilityAddTraits(.isHeader)
                    Text(place.summary).foregroundStyle(Color(.muted))
                }
                PlaceActions(place: place)
            }
            if let description = place.description { Section { Text(description).textSelection(.enabled) } }
            Section {
                if model.today.isPublicHolidayInBerlin { Hint.holiday }
                if let status = place.openingHours.status(at: model.now) { OpeningStatusText(status: status) }
                OpeningTimes(hours: place.openingHours)
            } header: {
                GroupHeader(title: .openingHours)
            }
            Section {
                Text(place.address).textSelection(.enabled)
                if let transport = place.publicTransport {
                    Label(transport, systemImage: "tram")
                        .accessibilityLabel(Text("\(Text(.publicTransport)): \(transport)"))
                }
            } header: {
                GroupHeader(title: .address)
            }
            if hasSeats || !accessibility.isEmpty || !otherFeatures.isEmpty {
                Section {
                    goodToKnow
                } header: {
                    GroupHeader(title: .features)
                }
            }
            if place.photos.count > 1 {
                PhotoRow(photos: place.photos, indices: 1..<place.photos.count)
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
        }
        .navigationBarTitleDisplayMode(.inline)
        .photoViewer()
    }

    /// One card for everything, because most places have only one or two facts of each kind.
    private var goodToKnow: some View {
        VStack(alignment: .leading, spacing: 12) {
            if hasSeats {
                FlowLayout(spacing: 24) {
                    if let seats = place.seatsIndoor { seatsText(.seatsIndoor(seats), "chair") }
                    if let seats = place.seatsOutdoor { seatsText(.seatsOutdoor(seats), "sun.max") }
                }
            }
            if !accessibility.isEmpty {
                FlowLayout(spacing: 24) {
                    ForEach(accessibility, id: \.icon) { iconText($0.text, $0.icon) }
                }
            }
            if !otherFeatures.isEmpty {
                FlowLayout(spacing: 8, rowSpacing: 8) {
                    ForEach(otherFeatures, id: \.self) { feature in
                        Text(feature.label)
                            .font(.subheadline.weight(.medium))
                            .padding(.horizontal, 10)
                            .padding(.vertical, 6)
                            .foregroundStyle(Color(.onSoftGreen))
                            .background(Color(.softGreen), in: .rect(cornerRadius: 10))
                    }
                }
            }
        }
        .padding(.vertical, 4)
    }

    private func iconText(_ text: LocalizedStringResource, _ icon: String) -> some View {
        HStack(spacing: 8) {
            Image(systemName: icon).foregroundStyle(.tint).accessibilityHidden(true)
            Text(text)
        }
    }

    /// The icon shows what the number means. VoiceOver needs a word for it.
    private func seatsText(_ text: LocalizedStringResource, _ icon: String) -> some View {
        iconText(text, icon)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(Text("\(Text(.seats)): \(Text(text))"))
    }

    private var hasSeats: Bool { place.seatsIndoor != nil || place.seatsOutdoor != nil }

    private var otherFeatures: [PlaceFeature] {
        PlaceFeature.allCases.filter(place.features.subtracting(featuresWithIcon).contains)
    }

    /// What the source says about wheelchairs. Empty if it is unknown.
    private var accessibility: [(text: LocalizedStringResource, icon: String)] {
        var lines: [(text: LocalizedStringResource, icon: String)] = []
        let hasNoEntrance = place.missingFeatures.contains(.wheelchairAccessible)
        if place.features.contains(.wheelchairAccessible) { lines.append((.featureWheelchair, "figure.roll")) }
        if hasNoEntrance { lines.append((.noWheelchair, "xmark")) }
        if place.features.contains(.accessibleToilet) { lines.append((.featureAccessibleToilet, "toilet")) }
        // Nobody needs to know this about a place without a way in.
        if place.missingFeatures.contains(.accessibleToilet) && !hasNoEntrance {
            lines.append((.noAccessibleToilet, "toilet"))
        }
        return lines
    }
}

/// One button for everything the place has.
private struct PlaceActions: View {
    let place: Place

    var body: some View {
        ActionButtons {
            RouteButton(link: routeLink(to: place.coordinates))
            LinkButton(title: .actionCall, icon: "phone", address: place.phone.map(phoneLink))
            LinkButton(title: .actionWebsite, icon: "safari", address: place.website)
            LinkButton(title: .actionEmail, icon: "envelope", address: place.email.map { "mailto:\($0)" })
            LinkButton(title: .actionReview, icon: "text.quote", address: place.reviewURL)
        }
    }
}

private struct OpeningTimes: View {
    let hours: OpeningHours

    var body: some View {
        if hours.hasTimes {
            Grid(alignment: .leading, horizontalSpacing: 20, verticalSpacing: 6) {
                ForEach(hours.grouped(), id: \.firstDay) { days in
                    GridRow {
                        Text(name(of: days))
                        if let time = days.time {
                            Text(time.text)
                        } else {
                            Text(.closed).foregroundStyle(Color(.muted))
                        }
                    }
                    .accessibilityElement(children: .combine)
                }
            }
        } else if hours.note == nil {
            Text(.openingHoursUnknown)
        }
        if let note = hours.note { Text(note).foregroundStyle(Color(.muted)) }
    }

    private func name(of days: OpeningDays) -> String {
        // The first day of the source is Monday, the first one of the calendar is Sunday.
        let names = weekdayNames
        let first = names[(days.firstDay + 1) % 7]
        return days.firstDay == days.lastDay ? first : "\(first)–\(names[(days.lastDay + 1) % 7])"
    }
}
