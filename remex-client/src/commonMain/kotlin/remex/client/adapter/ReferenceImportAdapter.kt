package remex.client.adapter

/**
 * Reads the input of a program as the references that the program body gets, like `Int.adapter` or
 * the companion of a `@ProgramInput` model.
 *
 * The compiler plugin generates one for each input model, so a program passes the companion, as in
 * `creating(Order, Int.adapter) { order -> ... }`.
 *
 * @param Input the type of the input, like `Order`
 * @param Import what the program body gets, like the model whose fields are references
 */
public fun interface ReferenceImportAdapter<Input, Import> {

    /**
     * Creates what the program body gets, importing each property of the input in order. The
     * generated adapters implement it.
     */
    public fun ReferenceImporter<Input>.create(): Import
}