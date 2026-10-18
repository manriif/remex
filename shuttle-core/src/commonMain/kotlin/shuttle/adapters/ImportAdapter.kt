package shuttle.adapters

public fun interface ImportAdapter<Input, Import> {

    public fun Importer<Input>.create(): Import
}