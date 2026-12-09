import SwiftUI
import SwiftData

struct ContentView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \TransactionRecord.occurredAt, order: .reverse)
    private var transactions: [TransactionRecord]

    @State private var showingAddTransaction = false

    private var income: Double {
        transactions.filter { $0.direction == "Income" }.reduce(0) { $0 + $1.amount }
    }

    private var expenses: Double {
        transactions.filter { $0.direction == "Expense" }.reduce(0) { $0 + $1.amount }
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("BirrFlow")
                            .font(.title2.bold())
                        Text("Your money, clearly tracked.")
                            .foregroundStyle(.secondary)
                        HStack(spacing: 12) {
                            summaryCard(title: "Income", value: income, tint: .green)
                            summaryCard(title: "Expenses", value: expenses, tint: .red)
                        }
                        Text("Net balance")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                        Text(amount(income - expenses))
                            .font(.largeTitle.bold())
                            .monospacedDigit()
                    }
                    .padding(.vertical, 8)
                }

                Section("Recent transactions") {
                    if transactions.isEmpty {
                        ContentUnavailableView(
                            "No transactions yet",
                            systemImage: "list.bullet.rectangle",
                            description: Text("Add your first income or expense to start tracking.")
                        )
                    } else {
                        ForEach(transactions) { transaction in
                            HStack(spacing: 12) {
                                Image(systemName: transaction.direction == "Income" ? "arrow.down.left.circle.fill" : "arrow.up.right.circle.fill")
                                    .font(.title2)
                                    .foregroundStyle(transaction.direction == "Income" ? .green : .red)
                                VStack(alignment: .leading, spacing: 3) {
                                    Text(transaction.title).font(.headline)
                                    Text("\(transaction.category) • \(transaction.occurredAt.formatted(date: .abbreviated, time: .omitted))")
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                                Spacer()
                                Text("\(transaction.direction == "Income" ? "+" : "−")\(amount(transaction.amount))")
                                    .fontWeight(.semibold)
                                    .monospacedDigit()
                            }
                        }
                        .onDelete(perform: deleteTransactions)
                    }
                }
            }
            .navigationTitle("Overview")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        showingAddTransaction = true
                    } label: {
                        Label("Add", systemImage: "plus")
                    }
                }
            }
            .sheet(isPresented: $showingAddTransaction) {
                AddTransactionView()
            }
        }
    }

    private func summaryCard(title: String, value: Double, tint: Color) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title).font(.caption).foregroundStyle(.secondary)
            Text(amount(value))
                .font(.headline)
                .monospacedDigit()
                .foregroundStyle(tint)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(12)
        .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 14))
    }

    private func amount(_ value: Double) -> String {
        value.formatted(.currency(code: "ETB"))
    }

    private func deleteTransactions(at offsets: IndexSet) {
        for index in offsets {
            modelContext.delete(transactions[index])
        }
    }
}

private struct AddTransactionView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var modelContext

    @State private var title = ""
    @State private var amount = ""
    @State private var direction = "Expense"
    @State private var category = "Other"
    @State private var note = ""
    @State private var occurredAt = Date.now

    private let categories = ["Food", "Transport", "Bills", "Shopping", "Salary", "Business", "Other"]

    var body: some View {
        NavigationStack {
            Form {
                TextField("Title", text: $title)
                TextField("Amount (ETB)", text: $amount)
                    .keyboardType(.decimalPad)
                Picker("Type", selection: $direction) {
                    Text("Expense").tag("Expense")
                    Text("Income").tag("Income")
                }
                Picker("Category", selection: $category) {
                    ForEach(categories, id: \.self) { Text($0) }
                }
                DatePicker("Date", selection: $occurredAt, displayedComponents: .date)
                TextField("Note (optional)", text: $note, axis: .vertical)
            }
            .navigationTitle("New transaction")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save", action: save)
                        .disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || parsedAmount <= 0)
                }
            }
        }
    }

    private var parsedAmount: Double {
        Double(amount.replacingOccurrences(of: ",", with: ".")) ?? 0
    }

    private func save() {
        let transaction = TransactionRecord(
            title: title.trimmingCharacters(in: .whitespacesAndNewlines),
            amount: parsedAmount,
            direction: direction,
            category: category,
            note: note,
            occurredAt: occurredAt
        )
        modelContext.insert(transaction)
        dismiss()
    }
}
