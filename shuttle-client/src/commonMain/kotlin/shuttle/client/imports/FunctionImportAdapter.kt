package shuttle.client.imports

import shuttle.client.compiler.reference.ReferenceDescriptor

public interface FunctionImportAdapter<Input, Import>:
    ImportAdapter<Input, Import>,
    ReferenceDescriptor<Import> {
}