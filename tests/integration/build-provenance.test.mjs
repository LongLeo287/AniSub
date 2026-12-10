import test from 'node:test';
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../../', import.meta.url));
const wrapperProperties = `${root}/apps/android/gradle/wrapper/gradle-wrapper.properties`;
const wrapperJar = `${root}/apps/android/gradle/wrapper/gradle-wrapper.jar`;
const OFFICIAL_BIN_8111 = 'f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6';
const OFFICIAL_WRAPPER_JAR = '2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046';

function properties(path) {
  return Object.fromEntries(readFileSync(path, 'utf8').split(/\r?\n/)
    .filter(line => line && !line.startsWith('#'))
    .map(line => {
      const i = line.indexOf('=');
      return [line.slice(0, i), line.slice(i + 1)];
    }));
}

function sha256(path) {
  return createHash('sha256').update(readFileSync(path)).digest('hex');
}

test('Gradle wrapper pins the official 8.11.1 binary distribution', () => {
  const p = properties(wrapperProperties);
  assert.equal(p.distributionUrl,
    'https\\://services.gradle.org/distributions/gradle-8.11.1-bin.zip');
  assert.equal(p.distributionSha256Sum, OFFICIAL_BIN_8111);
});

test('checked-in Gradle wrapper JAR matches the official checksum', () => {
  assert.equal(sha256(wrapperJar), OFFICIAL_WRAPPER_JAR);
});
