package test

import remex.annotation.Model

@Model
class Model(val value: Int) {

    companion object {

        const val DEFAULT: Int = 0
    }
}
