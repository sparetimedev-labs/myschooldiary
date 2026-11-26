import SwiftUI
import shared

@main
struct iOSApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    let nsUrl = url as NSURL
                    let isAccessing = nsUrl.startAccessingSecurityScopedResource()
                    defer {
                        if isAccessing {
                            nsUrl.stopAccessingSecurityScopedResource()
                        }
                    }
                    if let data = try? Data(contentsOf: url),
                       let json = String(data: data, encoding: .utf8) {
                        MainViewControllerKt.forwardIncomingOrario(json: json)
                    }
                }
        }
    }
}
