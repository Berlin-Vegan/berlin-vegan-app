import Foundation

private let simpleLetters: [Unicode.Scalar: String] = {
    let groups = [
        "a": "äáàâãå", "e": "éèêë", "i": "íìîïı", "o": "öóòôõø", "u": "üúùû",
        "c": "ç", "g": "ğ", "n": "ñ", "s": "ş", "ss": "ß", "'": "’",
    ]
    return Dictionary(
        uniqueKeysWithValues: groups.flatMap { simple, letters in
            letters.unicodeScalars.map { ($0, simple) }
        })
}()

extension StringProtocol {
    /// Lower case and without accents, so "cafe" also finds "Café".
    func simplified() -> String {
        var result = String.UnicodeScalarView()
        for letter in lowercased().unicodeScalars {
            if !letter.isASCII, let simple = simpleLetters[letter] {
                result.append(contentsOf: simple.unicodeScalars)
            } else {
                result.append(letter)
            }
        }
        return String(result)
    }

    /// True if every word of `query` is in this text, which has to be `simplified()`.
    func containsWords(_ query: String) -> Bool {
        query.simplified().split(separator: " ").allSatisfy { contains($0) }
    }

    /// Without white space at the start.
    func trimmedStart() -> String {
        String(String.UnicodeScalarView(unicodeScalars.drop { $0.properties.isWhitespace }))
    }

    /// Without white space at the end.
    func trimmedEnd() -> String {
        var scalars = String.UnicodeScalarView(unicodeScalars)
        while scalars.last?.properties.isWhitespace == true { scalars.removeLast() }
        return String(scalars)
    }

    /// Without white space at both ends.
    func trimmed() -> String { trimmedStart().trimmedEnd() }

    var isBlank: Bool { unicodeScalars.allSatisfy(\.properties.isWhitespace) }
}

extension String {
    var nilIfEmpty: String? { isEmpty ? nil : self }
}

/// A regular expression. Unlike `Regex` it can be shared between threads.
struct Pattern: Sendable {
    private let expression: NSRegularExpression

    init(_ pattern: String, ignoresCase: Bool = false) {
        // The patterns are constants, so a mistake shows up in the first test.
        expression = try! NSRegularExpression(pattern: pattern, options: ignoresCase ? .caseInsensitive : [])
    }

    /// The first match and its groups. A group that is not part of the match is empty.
    func firstMatch(in text: String) -> [String]? {
        expression.firstMatch(in: text, range: text.fullRange).map { $0.groups(in: text) }
    }

    func matchesAll(of text: String) -> Bool {
        firstMatch(in: text)?.first == text
    }

    func ranges(in text: String) -> [Range<String.Index>] {
        expression.matches(in: text, range: text.fullRange).compactMap { Range($0.range, in: text) }
    }

    func replaceMatches(in text: String, with replacement: ([String]) -> String) -> String {
        var result = ""
        var position = text.startIndex
        for match in expression.matches(in: text, range: text.fullRange) {
            guard let range = Range(match.range, in: text) else { continue }
            result += text[position..<range.lowerBound]
            result += replacement(match.groups(in: text))
            position = range.upperBound
        }
        return result + text[position...]
    }
}

extension String {
    fileprivate var fullRange: NSRange { NSRange(startIndex..., in: self) }
}

extension NSTextCheckingResult {
    fileprivate func groups(in text: String) -> [String] {
        (0..<numberOfRanges).map { index in Range(range(at: index), in: text).map { String(text[$0]) } ?? "" }
    }
}

extension Sequence {
    /// Keeps only the first element for each key.
    func distinct<Key: Hashable>(by key: (Element) -> Key) -> [Element] {
        var known = Set<Key>()
        return filter { known.insert(key($0)).inserted }
    }

    /// Elements with the same key keep their order.
    func sorted(by key: (Element) -> some Comparable) -> [Element] {
        map { (key($0), $0) }.sorted { $0.0 < $1.0 }.map(\.1)
    }
}
