import SwiftUI
#if canImport(UIKit)
import UIKit
#endif

enum Haptics {
    static func selection() {
        #if canImport(UIKit)
        UISelectionFeedbackGenerator().selectionChanged()
        #endif
    }

    static func impact(_ style: Style = .soft) {
        #if canImport(UIKit)
        let generator = UIImpactFeedbackGenerator(style: style.uikit)
        generator.impactOccurred()
        #endif
    }

    enum Style {
        case light, soft, medium, rigid, heavy

        #if canImport(UIKit)
        var uikit: UIImpactFeedbackGenerator.FeedbackStyle {
            switch self {
            case .light:  return .light
            case .soft:   return .soft
            case .medium: return .medium
            case .rigid:  return .rigid
            case .heavy:  return .heavy
            }
        }
        #endif
    }
}
