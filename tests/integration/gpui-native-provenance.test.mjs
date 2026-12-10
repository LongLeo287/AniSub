import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../../', import.meta.url));
const gradle = readFileSync(`${root}/apps/android/app/build.gradle`, 'utf8');
const manifest = JSON.parse(readFileSync(`${root}/apps/android/gpui-native-artifacts.json`, 'utf8'));

test('GPUI native integrity pins the Rust source digest before packaging', () => {
  assert.equal(typeof manifest.sourceSha256, 'string');
  assert.match(manifest.sourceSha256, /^[0-9a-f]{64}$/);
  assert.match(gradle, /sourceSha256/);
  assert.match(gradle, /src\/lib\.rs/);
  assert.match(gradle, /Source SHA-256 mismatch/);
});
