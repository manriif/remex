package shuttle.client.adapter

import shuttle.adapter.ExportAdapter

// Adapts a program model that crosses in both directions through a single twin of references.
public interface ReferenceTransferAdapter<Model, Transfer> :
    ReferenceImportAdapter<Model, Transfer>,
    ExportAdapter<Transfer, Model>
