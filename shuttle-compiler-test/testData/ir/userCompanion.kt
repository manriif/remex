package test

import shuttle.annotation.FunctionInput
import shuttle.annotation.FunctionOutput

@FunctionInput
@FunctionOutput
class Model(val value: Int) {

    companion object {

        const val DEFAULT: Int = 0
    }
}
