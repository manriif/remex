package shuttle.client.adapter

public fun interface ReferenceImportAdapter<Input, Import> {

    public fun ReferenceImporter<Input>.create(): Import
}