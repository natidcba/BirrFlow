import Foundation
import SwiftData

@Model
final class TransactionRecord {
    var id: UUID
    var title: String
    var amount: Double
    var currencyCode: String
    var direction: String
    var category: String
    var note: String
    var occurredAt: Date

    init(
        title: String,
        amount: Double,
        currencyCode: String = "ETB",
        direction: String,
        category: String,
        note: String = "",
        occurredAt: Date = .now
    ) {
        self.id = UUID()
        self.title = title
        self.amount = amount
        self.currencyCode = currencyCode
        self.direction = direction
        self.category = category
        self.note = note
        self.occurredAt = occurredAt
    }
}
