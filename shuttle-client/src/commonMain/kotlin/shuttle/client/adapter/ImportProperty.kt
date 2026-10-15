package shuttle.client.adapter

import shuttle.client.dsl.reference.FlowReference
import shuttle.client.dsl.reference.Reference
import shuttle.client.field.FieldGetter

internal sealed interface ImportProperty<Root> {

    class OfReference<Root>(val getter: FieldGetter<Root, Reference<*>>) : ImportProperty<Root>

    class OfFlow<Root>(val getter: FieldGetter<Root, FlowReference<*>>) : ImportProperty<Root>
}
