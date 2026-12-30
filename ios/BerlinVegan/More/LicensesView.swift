import SwiftUI

/// The libraries in the app, each with the text of its license from the folder "Licenses".
struct LicensesView: View {
    var body: some View {
        PageList {
            ForEach(licenses, id: \.self) { file in
                Section {
                    Text((try? String(contentsOf: file, encoding: .utf8)) ?? "").font(.footnote).textSelection(.enabled)
                } header: {
                    Text(file.deletingPathExtension().lastPathComponent)
                }
                .headerProminence(.increased)
            }
        }
        .navigationTitle(.licenses)
        .navigationBarTitleDisplayMode(.inline)
    }

    private var licenses: [URL] {
        (Bundle.main.urls(forResourcesWithExtension: "txt", subdirectory: nil) ?? [])
            .sorted { $0.lastPathComponent < $1.lastPathComponent }
    }
}
