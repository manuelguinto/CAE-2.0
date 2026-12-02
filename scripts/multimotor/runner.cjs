const fs = require('node:fs');
const { spawnSync } = require('node:child_process');

try {
  const { model, prompt, key, proxy } = JSON.parse(fs.readFileSync(0, 'utf8'));
  if (!/^gemini-[a-z0-9.-]+$/.test(model) || typeof key !== 'string' || !key ||
      typeof prompt !== 'string' || !prompt) process.exit(2);
  const home = fs.mkdtempSync('/tmp/cae-gemini-');
  fs.mkdirSync(home + '/.gemini', { mode: 0o700 });
  const settings = JSON.parse(fs.readFileSync('/home/node/.gemini/settings.json', 'utf8'));
  settings.general = { ...settings.general, maxAttempts: 1 };
  fs.writeFileSync(home + '/.gemini/settings.json', JSON.stringify(settings), { mode: 0o600 });
  fs.writeFileSync(home + '/.gemini/trustedFolders.json', '{"/work":"TRUST_FOLDER"}', { mode: 0o600 });
  const guard = home + '/provider-guard.cjs';
  fs.writeFileSync(guard, `
    const originalFetch = globalThis.fetch;
    const model = process.env.CAE_APPROVED_MODEL;
    let generationStarted = false;
    globalThis.fetch = (resource, options) => {
      const url = new URL(resource?.url ?? resource);
      const method = (options?.method ?? resource?.method ?? 'GET').toUpperCase();
      const provider = url.origin === 'https://generativelanguage.googleapis.com';
      const path = '/v1beta/models/' + model;
      if (provider && method === 'GET' && url.pathname === path) {
        return originalFetch(resource, { ...options, redirect: 'error' });
      }
      if (provider && method === 'POST' && !generationStarted &&
          [path + ':generateContent', path + ':streamGenerateContent'].includes(url.pathname)) {
        generationStarted = true;
        return originalFetch(resource, { ...options, redirect: 'error' });
      }
      return Promise.reject(new Error('CAE_PROVIDER_REQUEST_DENIED'));
    };
  `, { mode: 0o600 });
  const run = spawnSync('gemini', ['--model', model, '--approval-mode', 'plan',
    '--output-format', 'json', '--prompt', prompt], {
    cwd: '/work',
    env: { HOME: home, GEMINI_CLI_HOME: home, PATH: process.env.PATH, GEMINI_API_KEY: key, HTTPS_PROXY: proxy, HTTP_PROXY: proxy, CAE_APPROVED_MODEL: model, NODE_OPTIONS: '--require ' + guard },
    encoding: 'utf8',
    maxBuffer: 2 * 1024 * 1024
  });
  process.stdout.write(run.stdout || '');
  process.stderr.write(run.stderr || '');
  process.exitCode = run.status ?? 2;
} catch {
  process.exitCode = 2;
}




