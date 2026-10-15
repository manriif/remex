package shuttle.client.dsl.enumerable

internal interface ProgressionInternal<T, S> :
    EnumerableInternal<T>,
    Progression<T, S>