import ProjectDescription

// Tuist manifest. Generates MobileTerminal.xcodeproj.
// Run `tuist generate` on a Mac with Tuist 4+ installed.

let project = Project(
    name: "MobileTerminal",
    organizationName: "Schenkei",
    options: .options(
        defaultKnownRegions: ["en", "de"],
        developmentRegion: "en"
    ),
    packages: [
        .remote(
            url: "https://github.com/migueldeicaza/SwiftTerm",
            requirement: .upToNextMajor(from: "1.2.0")
        ),
        .remote(
            url: "https://github.com/orlandos-nl/Citadel",
            requirement: .upToNextMajor(from: "0.8.0")
        )
    ],
    settings: .settings(
        base: [
            "SWIFT_VERSION": "5.10",
            "IPHONEOS_DEPLOYMENT_TARGET": "26.0",
            "TARGETED_DEVICE_FAMILY": "1,2",
            "ENABLE_USER_SCRIPT_SANDBOXING": "YES",
            "SWIFT_STRICT_CONCURRENCY": "complete"
        ],
        configurations: [
            .debug(name: "Debug"),
            .release(name: "Release")
        ]
    ),
    targets: [
        .target(
            name: "MobileTerminal",
            destinations: [.iPhone, .iPad],
            product: .app,
            bundleId: "com.schenkei.mobileterminal",
            deploymentTargets: .iOS("26.0"),
            infoPlist: .file(path: "MobileTerminal/Resources/Info.plist"),
            sources: ["MobileTerminal/**/*.swift"],
            resources: ["MobileTerminal/Resources/Assets.xcassets"],
            entitlements: .file(path: "MobileTerminal/Resources/MobileTerminal.entitlements"),
            dependencies: [
                .package(product: "SwiftTerm"),
                .package(product: "Citadel")
            ],
            settings: .settings(base: [
                "CODE_SIGN_STYLE": "Automatic",
                "DEVELOPMENT_TEAM": "",
                "CURRENT_PROJECT_VERSION": "1",
                "MARKETING_VERSION": "0.1.0"
            ])
        ),
        .target(
            name: "MobileTerminalTests",
            destinations: [.iPhone, .iPad],
            product: .unitTests,
            bundleId: "com.schenkei.mobileterminal.tests",
            deploymentTargets: .iOS("26.0"),
            infoPlist: .default,
            sources: ["MobileTerminalTests/**/*.swift"],
            dependencies: [
                .target(name: "MobileTerminal")
            ]
        )
    ],
    schemes: [
        .scheme(
            name: "MobileTerminal",
            shared: true,
            buildAction: .buildAction(targets: ["MobileTerminal"]),
            testAction: .targets(["MobileTerminalTests"]),
            runAction: .runAction(configuration: "Debug")
        )
    ]
)
