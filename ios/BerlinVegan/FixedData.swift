#if DEBUG
import BerlinVeganCore
import Foundation

/// Answers for the UI tests, so a change on the website cannot break them. Only the map still comes from the web.
enum FixedData {
    static var isWanted: Bool { ProcessInfo.processInfo.arguments.contains("-fixed-data") }

    /// The whole app with this data and empty storage.
    static func model() -> AppModel {
        let client = HTTPClient { request in
            let url = request.url!
            let text = answer(to: url)
            let response = HTTPURLResponse(
                url: url, statusCode: text == nil ? 404 : 200, httpVersion: nil, headerFields: nil
            )!
            return (Data((text ?? "").utf8), response)
        }
        return AppModel(directory: .temporaryDirectory.appending(path: UUID().uuidString), client: client)
    }
}

nonisolated private func answer(to url: URL) -> String? {
    let path = url.path()
    return switch url.lastPathComponent {
    case "basic.ics": calendar()
    case "GastroLocations.json": restaurants
    case "ShoppingLocations.json": shops
    case "posts": articles
    case "users": #"[{"id":1,"name":"Kim"}]"#
    case "media": #"[{"id":1,"source_url":"\#(photo)","media_details":{"sizes":[]}}]"#
    default: path.contains("/posts/") || path.contains("/pages/") ? articleText : nil
    }
}

/// A few green pixels. An address of this kind needs no connection.
nonisolated private let photo =
    "data:image/png;base64,"
    + "iVBORw0KGgoAAAANSUhEUgAAAAgAAAAGCAIAAABxZ0isAAAAYklEQVR42g3JEQJFQQhA0b+6OL4cx+3gSZIkSTIyq/"
    + "xz9PziEodYYogmikji4+cXP/jigzdeeOIv7GIHW2ywxgpL7AUXDiwMNBQkvNCLHnTRQRstNNEXcpGDLDJII4Uk8vEH"
    + "JDc/Sc/QGLcAAAAASUVORK5CYII="

nonisolated private func place(
    _ id: String, _ name: String, tag: String, latitude: Double, longitude: Double
) -> String {
    """
    {"id":"\(id)","name":"\(name)","street":"Teststr. 1","cityCode":"10117","city":"Berlin","vegan":5,"tags":["\(tag)"],
     "latCoord":\(latitude),"longCoord":\(longitude),"organic":1,"reviewURL":"0","comment":"Ein Ort zum Testen.",
     "pictures":[{"url":"\(photo)","width":800,"height":600}]}
    """
}

nonisolated private let restaurants =
    "["
    + [
        place("a", "Alpha Café", tag: "Cafe", latitude: 52.52, longitude: 13.405),
        place("b", "Beta Bistro", tag: "Imbiss", latitude: 52.53, longitude: 13.42),
        place("c", "Gamma Restaurant", tag: "Restaurant", latitude: 52.51, longitude: 13.39),
        place("d", "Delta Bar", tag: "Bar", latitude: 52.535, longitude: 13.38),
        place("e", "Epsilon Eis", tag: "Eiscafe", latitude: 52.505, longitude: 13.43),
    ].joined(separator: ",") + "]"

nonisolated private let shops =
    "["
    + [
        place("f", "Zeta Laden", tag: "foods", latitude: 52.525, longitude: 13.41),
        place("g", "Eta Markt", tag: "supermarket", latitude: 52.515, longitude: 13.4),
    ].joined(separator: ",") + "]"

nonisolated private let articles =
    "["
    + (1...6).map { id in
        """
        {"id":\(id),"date":"2026-01-0\(7 - id)T10:00:00","modified":"2026-01-07T10:00:00","author":1,"featured_media":1,
         "link":"https://www.berlin-vegan.de/blog/\(id)/","title":{"rendered":"Test article \(id)"}}
        """
    }.joined(separator: ",") + "]"

nonisolated private let articleText =
    #"{"content":{"rendered":""#
    + (1...20).map { number in
        "<p>Paragraph \(number) is long enough to fill more than one line, so that the page can scroll.</p>"
    }.joined() + #""}}"#

/// Starts today, because the app hides events that are over. There is something on every day for three months, so the
/// list is long and today is never empty.
nonisolated private func calendar() -> String {
    let today = berlinTime().date
    func time(_ date: LocalDate, _ hour: Int) -> String {
        "\(date.description.replacing("-", with: ""))T\(hour)0000"
    }
    let daily = [(10, "Test brunch"), (13, "Test lunch"), (16, "Test cake"), (19, "Test dinner")].map { hour, title in
        """
        BEGIN:VEVENT
        UID:\(hour)
        SUMMARY:\(title)
        LOCATION:Teststr. 3
        DESCRIPTION:Bring something
        DTSTART;TZID=Europe/Berlin:\(time(today, hour))
        DTEND;TZID=Europe/Berlin:\(time(today, hour + 2))
        RRULE:FREQ=DAILY;COUNT=90
        END:VEVENT
        """
    }
    return """
        BEGIN:VCALENDAR
        \(daily.joined(separator: "\n"))
        BEGIN:VEVENT
        UID:exhibition
        SUMMARY:Test exhibition
        DTSTART;VALUE=DATE:\(time(today, 10).prefix(8))
        RRULE:FREQ=DAILY;COUNT=90
        END:VEVENT
        END:VCALENDAR

        """
}
#endif
