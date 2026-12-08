import { execFileSync } from 'node:child_process';
import { pathToFileURL } from 'node:url';
import { analyzeCommits } from '@semantic-release/commit-analyzer';
import semver from 'semver';

function git(repo: string, ...args: string[]) {
  return execFileSync('git', args, { cwd: repo, encoding: 'utf8', maxBuffer: 16 * 1024 * 1024 }).trim();
}

export async function planPreview(repo: string, ref = 'HEAD') {
  const head = git(repo, 'rev-parse', '--verify', '--end-of-options', ref + '^{commit}');
  // Only version tags describing this history count. Never use an unrelated branch's tag as a baseline.
  const baseline = git(repo, 'tag', '--merged', head, '--list', 'v*').split('\n')
    .filter(tag => /^v[0-9]/.test(tag) && semver.valid(tag) && !tag.includes('+'))
    .sort(semver.rcompare)[0];
  const range = baseline ? `${baseline}..${head}` : head;
  const messages = git(repo, 'log', '-z', '--format=%B', range, '--').split('\0').filter(message => message.trim());
  const noOutput = { log() {} };
  const bump = await analyzeCommits({ preset: 'conventionalcommits' }, {
    cwd: repo, commits: messages.map(message => ({ message })), logger: noOutput,
  });
  if (!bump) return null;
  const last = baseline ? semver.parse(baseline) : null;
  const next = semver.inc(last ? `${last.major}.${last.minor}.${last.patch}` : '0.0.0', bump);
  if (!next) throw new Error('Unsupported commit release type');
  return `v${next}-preview.1`;
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const tag = await planPreview(process.argv[2] ?? process.cwd(), process.argv[3]);
  if (tag) process.stdout.write(tag + '\n');
}
