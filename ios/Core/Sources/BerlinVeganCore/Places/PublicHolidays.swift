/// Month and day of holidays with the same date every year. International Women's Day is only a holiday in some states.
private let fixedHolidays = [(1, 1), (3, 8), (5, 1), (10, 3), (12, 25), (12, 26)]

/// Holidays that Berlin has only once: 75 years after the uprising of 1953.
private let singleHolidays: Set = [LocalDate(2028, 6, 17)]

/// Good Friday, Easter Monday, Ascension Day and Whit Monday, in days after Easter Sunday.
private let holidaysAroundEaster = [-2, 1, 39, 50]

extension LocalDate {
    /// Public holidays in Berlin. Easter Sunday and Whit Sunday are missing because they are Sundays anyway.
    public var isPublicHolidayInBerlin: Bool {
        fixedHolidays.contains { $0 == (month, day) } ||
            singleHolidays.contains(self) ||
            holidaysAroundEaster.contains { easterSunday(year).adding(.day, $0) == self }
    }

    public var isWorldVeganDay: Bool { month == 11 && day == 1 }
}

/// The anonymous Gregorian algorithm, also known as Meeus/Jones/Butcher.
func easterSunday(_ year: Int) -> LocalDate {
    let a = year % 19
    let b = year / 100
    let c = year % 100
    let d = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30
    let e = (32 + 2 * (b % 4) + 2 * (c / 4) - d - c % 4) % 7
    let f = d + e - 7 * ((a + 11 * d + 22 * e) / 451) + 114
    return LocalDate(year, f / 31, f % 31 + 1)
}
