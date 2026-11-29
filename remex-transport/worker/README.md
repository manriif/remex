# Remex Transport Worker

The transport of a page and the server that its Web Worker runs, on JS and Wasm in a browser. Each
connection gets a message channel of its own. [Transports](../../docs/transports.md#worker) tells
how to set it up.

# Package remex.transport.worker

`WorkerClientTransport`, which starts the worker from the page, and `WorkerServerTransport`, which
serves the page from the worker.
