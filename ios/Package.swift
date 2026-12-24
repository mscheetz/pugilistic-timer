// swift-tools-version: 5.9
import PackageDescription

// Pure logic package for fast tests on macOS or Linux. The Xcode app target
// compiles the same files directly from PugilisticTimer/Core.
let package = Package(
    name: "PugilisticTimerCore",
    platforms: [
        .iOS(.v16),
        .macOS(.v13),
    ],
    products: [
        .library(name: "PugilisticTimerCore", targets: ["PugilisticTimerCore"]),
    ],
    targets: [
        .target(
            name: "PugilisticTimerCore",
            path: "PugilisticTimer/Core"
        ),
        .testTarget(
            name: "PugilisticTimerCoreTests",
            dependencies: ["PugilisticTimerCore"],
            path: "Tests/PugilisticTimerCoreTests"
        ),
    ]
)
