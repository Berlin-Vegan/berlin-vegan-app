// swift-tools-version: 6.2
import PackageDescription

// Data and logic of the iOS app without any UI. It also builds for macOS, so the tests need no simulator.
let package = Package(
    name: "BerlinVeganCore",
    platforms: [.iOS("26.0"), .macOS(.v15)],
    products: [.library(name: "BerlinVeganCore", targets: ["BerlinVeganCore"])],
    dependencies: [
        // Reads the HTML of the articles.
        .package(url: "https://github.com/scinfu/SwiftSoup.git", exact: "2.15.1"),
    ],
    targets: [
        .target(name: "BerlinVeganCore", dependencies: ["SwiftSoup"]),
        .testTarget(name: "BerlinVeganCoreTests", dependencies: ["BerlinVeganCore"]),
    ]
)
