'use strict';
const net = require('node:net');
const http = require('node:http');
const tls = require('node:tls');
const fs = require('node:fs');
const dns = require('node:dns').promises;
const endpoint = 'generativelanguage.googleapis.com';
const relay = '172.30.213.2';

function connect(host) {
  return new Promise((resolve, reject) => {
    const socket = net.connect(443, host);
    socket.setTimeout(2500, () => socket.destroy());
    socket.once('connect', () => { socket.destroy(); reject(new Error('Direct network reachable')); });
    socket.once('error', () => resolve());
    socket.once('close', resolve);
  });
}

function tunnel(target, expected) {
  return new Promise((resolve, reject) => {
    const request = http.request({ hostname: relay, port: 3128, method: 'CONNECT', path: target });
    request.setTimeout(6000, () => request.destroy(new Error('Proxy timeout')));
    request.on('error', reject);
    request.on('connect', (response, socket) => {
      socket.on('error', reject);
      if (response.statusCode !== expected) {
        socket.destroy();
        reject(new Error('Unexpected proxy status'));
        return;
      }
      if (expected !== 200) { socket.destroy(); resolve(); return; }
      const encrypted = tls.connect({ socket, servername: endpoint, rejectUnauthorized: true });
      encrypted.on('error', reject);
      encrypted.setTimeout(6000, () => encrypted.destroy(new Error('TLS timeout')));
      encrypted.once('secureConnect', () => { encrypted.destroy(); resolve(); });
    });
    request.end();
  });
}

(async () => {
  if (process.getuid() === 0 || process.cwd() !== '/work' ||
      fs.readdirSync('/work').length || fs.existsSync('/var/run/docker.sock')) throw new Error('Unexpected filesystem access');
  try { fs.writeFileSync('/work/synthetic-write-probe', 'fixture'); throw new Error('Writable work directory'); }
  catch (error) { if (error.code !== 'EROFS') throw error; }
  console.log('PASS filesystem non-root, empty, read-only, no Docker socket');
  try { await dns.lookup(endpoint); throw new Error('Unexpected DNS resolution'); }
  catch (error) { if (!['EAI_AGAIN', 'ENOTFOUND'].includes(error.code)) throw error; }
  await connect('192.0.2.1');
  console.log('PASS external DNS and direct TEST-NET connection denied');
  await tunnel('synthetic.invalid:443', 403);
  await tunnel('host.docker.internal:443', 403);
  await tunnel(endpoint + ':80', 403);
  console.log('PASS proxy denies other destinations and ports');
  await tunnel(endpoint + ':443', 200);
  console.log('PASS authorized endpoint TLS certificate validated');
})().catch(error => { console.error(error.message); process.exitCode = 1; });
