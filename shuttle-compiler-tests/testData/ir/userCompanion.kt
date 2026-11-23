package test

import shuttle.annotation.FunctionTransfer

@FunctionTransfer
class Model(val value: Int) {

    companion object {

        const val DEFAULT: Int = 0
    }
}
