import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../../', import.meta.url));
const source = readFileSync(`${root}/apps/android/tools/make-release-manifest.mjs`, 'utf8');

test('release manifest verifies both Android v1 and v2 signatures', () => {
  assert.match(source, /'verify',\s*'--verbose',\s*'--print-certs'/,
    'manifest generation must request verbose signer-scheme verification');
  assert.match(source, /for \(const scheme of \['v1', 'v2'\]\)/,
    'manifest generation must check both required signing schemes');
  assert.match(source, /Verified using \$\{scheme\} scheme/,
    'manifest generation must reject a missing required signing scheme');
});
