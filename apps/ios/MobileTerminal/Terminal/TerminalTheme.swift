import SwiftUI
import SwiftTerm

/// Colour scheme consumed by SwiftTermView. We keep the palette as SwiftUI Colors
/// and convert to UIColor at install time, so designers can drop themes in as JSON
/// later without the terminal engine knowing.
struct TerminalTheme: Equatable, Identifiable {
    let id: String
    let name: String
    let background: Color
    let foreground: Color
    let cursor: Color
    let ansi: [Color] // 16 entries: 8 normal + 8 bright

    var ansiUIColors: [SwiftTerm.Color] {
        ansi.map { color in
            let ui = UIColor(color)
            var r: CGFloat = 0, g: CGFloat = 0, b: CGFloat = 0, a: CGFloat = 0
            ui.getRed(&r, green: &g, blue: &b, alpha: &a)
            return SwiftTerm.Color(
                red: UInt16(r * 65535),
                green: UInt16(g * 65535),
                blue: UInt16(b * 65535)
            )
        }
    }
}

extension TerminalTheme {
    static let tokyoNight = TerminalTheme(
        id: "tokyo-night",
        name: "Tokyo Night",
        background: Color(red: 0.10, green: 0.11, blue: 0.16),
        foreground: Color(red: 0.78, green: 0.81, blue: 0.93),
        cursor:     Color(red: 0.49, green: 0.72, blue: 1.00),
        ansi: [
            .init(red: 0.09, green: 0.10, blue: 0.14), // black
            .init(red: 0.97, green: 0.44, blue: 0.49), // red
            .init(red: 0.62, green: 0.81, blue: 0.53), // green
            .init(red: 0.94, green: 0.77, blue: 0.40), // yellow
            .init(red: 0.49, green: 0.72, blue: 1.00), // blue
            .init(red: 0.78, green: 0.59, blue: 0.94), // magenta
            .init(red: 0.47, green: 0.82, blue: 0.89), // cyan
            .init(red: 0.78, green: 0.81, blue: 0.93), // white
            .init(red: 0.27, green: 0.28, blue: 0.34), // bright black
            .init(red: 1.00, green: 0.51, blue: 0.56),
            .init(red: 0.73, green: 0.90, blue: 0.64),
            .init(red: 1.00, green: 0.84, blue: 0.47),
            .init(red: 0.58, green: 0.82, blue: 1.00),
            .init(red: 0.86, green: 0.69, blue: 1.00),
            .init(red: 0.55, green: 0.92, blue: 1.00),
            .init(red: 0.91, green: 0.93, blue: 1.00)
        ]
    )

    static let solarizedDark = TerminalTheme(
        id: "solarized-dark",
        name: "Solarized Dark",
        background: Color(red: 0.00, green: 0.17, blue: 0.21),
        foreground: Color(red: 0.51, green: 0.58, blue: 0.59),
        cursor:     Color(red: 0.71, green: 0.54, blue: 0.00),
        ansi: [
            .init(red: 0.03, green: 0.21, blue: 0.26),
            .init(red: 0.86, green: 0.20, blue: 0.18),
            .init(red: 0.52, green: 0.60, blue: 0.00),
            .init(red: 0.71, green: 0.54, blue: 0.00),
            .init(red: 0.15, green: 0.55, blue: 0.82),
            .init(red: 0.83, green: 0.21, blue: 0.51),
            .init(red: 0.16, green: 0.63, blue: 0.60),
            .init(red: 0.93, green: 0.91, blue: 0.84),
            .init(red: 0.00, green: 0.17, blue: 0.21),
            .init(red: 0.80, green: 0.29, blue: 0.09),
            .init(red: 0.35, green: 0.43, blue: 0.46),
            .init(red: 0.40, green: 0.48, blue: 0.51),
            .init(red: 0.51, green: 0.58, blue: 0.59),
            .init(red: 0.42, green: 0.44, blue: 0.77),
            .init(red: 0.58, green: 0.63, blue: 0.63),
            .init(red: 0.99, green: 0.96, blue: 0.89)
        ]
    )

    static let all: [TerminalTheme] = [.tokyoNight, .solarizedDark]
}
