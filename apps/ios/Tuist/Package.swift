// swift-tools-version: 5.10
// Tuist reads this file to pin SwiftPM dependencies when `tuist install` runs.
// Keep in sync with `packages:` in apps/ios/Project.swift.

import PackageDescription

#if TUIST
import ProjectDescription

let packageSettings = PackageSettings(
    productTypes: [
        "SwiftTerm": .framework,
        "Citadel": .framework
    ]
)
#endif

let package = Package(
    name: "MobileTerminalDeps",
    dependencies: [
        .package(url: "https://github.com/migueldeicaza/SwiftTerm", from: "1.2.0"),
        .package(url: "https://github.com/orlandos-nl/Citadel", from: "0.8.0")
    ]
)
