package remex.client.adapter

import remex.adapter.ExportAdapter

/**
 * The adapter of a `@ProgramInOut` model, which is both an input and an output of programs. The
 * compiler plugin generates it on the companion of the model.
 */
public interface ReferenceInOutAdapter<Model, InOut> :
    ReferenceImportAdapter<Model, InOut>,
    ExportAdapter<InOut, Model>
