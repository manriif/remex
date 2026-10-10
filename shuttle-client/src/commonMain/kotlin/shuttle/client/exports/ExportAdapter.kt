package shuttle.client.exports

import shuttle.client.compiler.reference.Reference.Primitive
import shuttle.client.compiler.reference.ReferenceDescriptor

public interface ExportAdapter<Export, Output> : ReferenceDescriptor<Export> {

    public fun Scope.convert(export: Export): Output

    public interface Scope {

        public val <T> Primitive<T, *>.value: T
    }
}