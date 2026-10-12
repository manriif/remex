package shuttle.client.dsl.range

internal interface ProgressionInternal<T, S> :
    EnumerableInternal<T>,
    Progression<T, S>