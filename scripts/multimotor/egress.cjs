'use strict';
const http = require('node:http');
const net = require('node:net');
const endpoint = 'generativelanguage.googleapis.com';
const proxy = http.createServer((_, response) => response.writeHead(403).end());
proxy.on('connect', (request, client, head) => {
  client.on('error', () => {});
  if (request.url !== endpoint + ':443') {
    client.end('HTTP/1.1 403 Forbidden\r\nConnection: close\r\n\r\n');
    return;
  }
  const upstream = net.connect(443, endpoint);
  upstream.setTimeout(65000, () => upstream.destroy());
  upstream.on('error', () => client.destroy());
  upstream.on('close', () => client.destroy());
  client.on('close', () => upstream.destroy());
  upstream.once('connect', () => {
    client.write('HTTP/1.1 200 Connection Established\r\n\r\n');
    if (head.length) upstream.write(head);
    client.pipe(upstream).pipe(client);
  });
});
proxy.listen(3128, process.argv[1]);
