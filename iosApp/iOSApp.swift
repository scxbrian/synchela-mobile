import SwiftUI

@main
struct iOSApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                // Compose draws its own safe areas, and the keyboard is handled on the
                // Kotlin side, so SwiftUI must not also inset the view.
                .ignoresSafeArea(.all)
                .ignoresSafeArea(.keyboard)
        }
    }
}
