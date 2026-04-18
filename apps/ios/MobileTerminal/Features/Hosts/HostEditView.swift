import SwiftUI

struct HostEditView: View {
    @State var host: SSHHost
    let onSave: (SSHHost) -> Void
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            Form {
                Section("Identity") {
                    TextField("Name", text: $host.name)
                    TextField("Hostname", text: $host.host)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    Stepper("Port: \(host.port)", value: $host.port, in: 1...65535)
                    TextField("Username", text: $host.username)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                }
                Section("Auth") {
                    Picker("Method", selection: $host.auth) {
                        Text("SSH Agent").tag(SSHHost.Auth.agent)
                        Text("Public Key").tag(SSHHost.Auth.publicKey(keyID: UUID()))
                        Text("Password").tag(SSHHost.Auth.password(keychainReference: host.id.uuidString))
                    }
                }
                Section("Session") {
                    TextField("Startup command", text: Binding(
                        get: { host.startupCommand ?? "" },
                        set: { host.startupCommand = $0.isEmpty ? nil : $0 }
                    ))
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()

                    Toggle("Claude Code aware", isOn: $host.claudeCodeAware)
                }
                Section("Tailnet") {
                    TextField("Tailnet name (optional)", text: Binding(
                        get: { host.tailnetName ?? "" },
                        set: { host.tailnetName = $0.isEmpty ? nil : $0 }
                    ))
                    .textInputAutocapitalization(.never)
                }
            }
            .navigationTitle(host.name.isEmpty ? "New Host" : host.name)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Save") { onSave(host) }
                        .disabled(host.host.isEmpty || host.username.isEmpty)
                }
            }
        }
    }
}
