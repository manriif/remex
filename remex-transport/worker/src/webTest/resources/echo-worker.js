// Stands for the server of a worker, at the level of the transport. It accepts each connection of
// the page and sends back every batch of messages as it comes. With a name in its address, like
// echo-worker.js?name=echo-1, it fails unless the page gave it that name.
const expected = new URL(self.location.href).searchParams.get('name');

if (expected !== null && self.name !== expected) {
    throw new Error(`Named ${self.name}, not ${expected}`);
}

self.addEventListener('message', (event) => {
    const port = event.ports[0];

    if (event.data && event.data.remex === 'connect' && port) {
        port.onmessage = (batch) => port.postMessage(batch.data);
    }
});

self.postMessage({ remex: 'ready' });
