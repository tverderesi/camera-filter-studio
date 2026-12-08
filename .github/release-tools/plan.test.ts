import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdtempSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { test } from 'node:test';
import { planPreview } from './plan.ts';

async function disposable(run: (repo: string, git: (...args: string[]) => string) => Promise<void>) {
  const repo = mkdtempSync(join(tmpdir(), 'preview-release-'));
  const git = (...args: string[]) => execFileSync('git', args, { cwd: repo, encoding: 'utf8', stdio: ['ignore','pipe','pipe'] }).trim();
  try {
    git('init', '--initial-branch=main');
    git('config', 'user.name', 'Fixture');
    git('config', 'user.email', 'fixture@example.invalid');
    git('commit', '--allow-empty', '-m', 'feat: a feature already released');
    git('tag', 'v0.1.0-preview.1');
    await run(repo, git);
  } finally { rmSync(repo, { recursive: true, force: true }); }
}

test('docs, tests and housekeeping after an existing preview do not release', () => disposable(async (repo, git) => {
  git('commit', '--allow-empty', '-m', 'docs: describe the new release flow');
  git('commit', '--allow-empty', '-m', 'chore(deps): bump an action');
  assert.equal(await planPreview(repo), null);
}));

test('fixes and features bump preview versions using the highest unreleased type', () => disposable(async (repo, git) => {
  git('commit', '--allow-empty', '-m', 'fix(player): handle an empty queue');
  assert.equal(await planPreview(repo), 'v0.1.1-preview.1');
  git('commit', '--allow-empty', '-m', 'feat(player): add a queue');
  assert.equal(await planPreview(repo), 'v0.2.0-preview.1');
  git('tag', 'v0.2.0-preview.1');
  assert.equal(await planPreview(repo), null, 'same run must not plan the same release after tagging');
}));

test('breaking markers are understood and off-branch tags cannot skip commits', () => disposable(async (repo, git) => {
  git('switch', '-c', 'other');
  git('commit', '--allow-empty', '-m', 'feat: unrelated work');
  git('tag', 'v7.0.0');
  git('switch', 'main');
  git('commit', '--allow-empty', '-m', 'feat(api)!: replace incompatible config');
  assert.equal(await planPreview(repo), 'v1.0.0-preview.1');
}));
