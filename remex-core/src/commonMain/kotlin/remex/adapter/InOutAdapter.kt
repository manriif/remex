package remex.adapter

import remex.annotation.FunctionInOut

/**
 * Adapts a model that crosses in both directions through a single twin, like a builtin or a
 * [FunctionInOut] model.
 *
 * @param Model the type of the model
 * @param InOut the type of its twin
 */
public interface InOutAdapter<Model, InOut> :
    ImportAdapter<Model, InOut>,
    Descriptor<InOut>,
    ExportAdapter<InOut, Model>
