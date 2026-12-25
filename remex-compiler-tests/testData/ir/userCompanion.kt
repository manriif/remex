package test

import remex.annotation.Model

@Model
class Model(val value: Int) {

    companion object {

        const val DEFAULT: Int = 0
    }
}

// The written companion of a generic model adapts nothing, its adapter class does.
@Model
class Page<T>(val items: List<T>) {

    companion object {

        const val LIMIT: Int = 10
    }
}
