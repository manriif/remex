package shuttle.adapter

// Adapts a model that crosses in both directions through a single twin.
public interface TransferAdapter<Model, Transfer> :
    ImportAdapter<Model, Transfer>,
    Descriptor<Transfer>,
    ExportAdapter<Transfer, Model>
