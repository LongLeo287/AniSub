import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../../', import.meta.url));
const source = readFileSync(`${root}/apps/android/app/build.gradle`, 'utf8');

function gate(name) {
  const start = source.indexOf(`tasks.register('${name}')`);
  assert.notEqual(start, -1, `missing ${name}`);
  const end = source.indexOf("tasks.named('preBuild')", start);
  assert.notEqual(end, -1, `${name} must be before preBuild wiring`);
  return source.slice(start, end);
}

test('sherpa native integrity rejects unmanifested files in selected ABIs', () => {
  const text = gate('verifyNativeLibs');
  assert.match(text, /expectedNativeFiles/);
  assert.match(text, /inputs\.files\(packagedAbis\.collect\s*\{/);
  assert.match(text, /listFiles\(\)/);
  assert.match(text, /Unexpected native library/);
});

test('GPUI native integrity rejects unmanifested files in selected ABIs', () => {
  const text = gate('verifyGpuiNativeLibs');
  assert.match(text, /expectedGpuiFiles/);
  assert.match(text, /inputs\.files\(packagedAbis\.collect\s*\{/);
  assert.match(text, /listFiles\(\)/);
  assert.match(text, /Unexpected GPUI native library/);
});
