package remex.client.adapter

import remex.adapter.ExportAdapter

/**
 * Adapts a program model that crosses in both directions through a single twin of references.
 */
public interface ReferenceInOutAdapter<Model, InOut> :
    ReferenceImportAdapter<Model, InOut>,
    ExportAdapter<InOut, Model>
