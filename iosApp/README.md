# iosApp

The Swift sources and Info.plist for the iOS target. The Xcode project itself is **not** in the
repository: a hand-written `project.pbxproj` is unreviewable and breaks on the first Xcode
upgrade. Create it once, locally:

1. Xcode → File → New → Project → iOS App. Name it `iosApp`, interface SwiftUI, language Swift.
   Put it in this folder and let it overwrite nothing.
2. Delete the generated `ContentView.swift` and `iosAppApp.swift`; add the two files already
   here (`iOSApp.swift`, `ContentView.swift`) and this `Info.plist`.
3. Build Phases → New Run Script Phase, before "Compile Sources":

       cd "$SRCROOT/.."
       ./gradlew :composeApp:embedAndSignAppleFrameworkForXcode

4. Build Settings → Framework Search Paths, add (recursive):

       $(SRCROOT)/../composeApp/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)

5. Build Settings → add a User-Defined setting `API_BASE`, with a different value for Debug and
   Release. `Info.plist` passes it through to the Kotlin side.

Alternatively, generate a fresh project from the Kotlin Multiplatform wizard
(kmp.jetbrains.com) and copy its `iosApp` folder in — then re-apply the two Swift files here.
