import MeApp
import SwiftUI

@main
struct ME: App {
    var body: some Scene {
        WindowGroup { Screens().ignoresSafeArea() }
    }
}

/// The app is written in Kotlin (see ../app); this puts it on the screen. The Kotlin code has a Context of its own, so SwiftUI's is written out in full.
struct Screens: UIViewControllerRepresentable {
    func makeUIViewController(context: UIViewControllerRepresentableContext<Screens>) -> UIViewController { PhoneKt.MainViewController() }
    func updateUIViewController(_ controller: UIViewController, context: UIViewControllerRepresentableContext<Screens>) {}
}
