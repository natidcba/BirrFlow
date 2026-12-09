import SwiftUI
import SwiftData

@main
struct BirrFlowiOSApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
        .modelContainer(for: TransactionRecord.self)
    }
}
