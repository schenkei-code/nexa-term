import ProjectDescription

let config = Config(
    compatibleXcodeVersions: .upToNextMajor("16.0"),
    swiftVersion: "5.10",
    generationOptions: .options(
        resolveDependenciesWithSystemScm: false,
        disablePackageVersionLocking: false
    )
)
