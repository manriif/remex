// Stands for the server of a worker, at the level of the transport. It accepts each connection of
// the page and sends back every batch of messages as it comes.
self.addEventListener('message', (event) => {
    const port = event.ports[0];

    if (event.data === 'remex.connect' && port) {
        port.onmessage = (batch) => port.postMessage(batch.data);
    }
});

self.postMessage('remex.ready');
