import Foundation

private let noonOfJanuary2000 = Date(timeIntervalSince1970: 946_728_000)
private let berlin = Coordinates(latitude: 52.52, longitude: 13.405)

/// The upper edge of the sun touches the horizon. The air bends the light, so the sun is already a bit lower.
private let heightAtSunset = radians(-0.833)

/// Whether the sun is below the horizon in Berlin. This is the short formula for the position of the sun from the
/// Astronomical Almanac. Its sunrise and sunset are right to about a minute.
public func isNightInBerlin(_ time: Date) -> Bool {
    let days = time.timeIntervalSince(noonOfJanuary2000) / 86_400
    let anomaly = radians(357.528 + 0.9856003 * days)
    let longitude = radians(280.460 + 0.9856474 * days + 1.915 * sin(anomaly) + 0.020 * sin(2 * anomaly))
    let tilt = radians(23.439)
    let rightAscension = atan2(cos(tilt) * sin(longitude), cos(longitude))
    let declination = asin(sin(tilt) * sin(longitude))
    let hourAngle = radians(280.46062 + 360.98564737 * days + berlin.longitude) - rightAscension
    let latitude = radians(berlin.latitude)
    let height = asin(sin(latitude) * sin(declination) + cos(latitude) * cos(declination) * cos(hourAngle))
    return height < heightAtSunset
}
