// Run the actual github-script step with a mocked, read-only Actions response.
import { readFileSync } from 'node:fs'
import assert from 'node:assert/strict'
import test from 'node:test'
const yaml = readFileSync(new URL('../.github/workflows/trainpilot-github-release.yml', import.meta.url), 'utf8')
const script = yaml.split('          script: |\n')[1].split('\n      - name:')[0]
const AsyncFunction = Object.getPrototypeOf(async () => {}).constructor
const identify = new AsyncFunction('github', 'context', 'core', 'process', script)
const apk = { name: 'trainpilot-persistent-signed-apk-pair', id: 1 }
const aab = { name: 'trainpilot-play-internal-aab-pair', id: 2 }
async function check(event, assets, skipped = true, trigger = 'workflow_run') {
  const output = {}
  const jobs = [{ name: 'Publish verified signed pair', conclusion: 'success',
    steps: ['Download staged Play Console AAB pair','Upload signed Play Console AAB pair']
      .map(name => ({ name, conclusion: skipped ? 'skipped' : 'success' })) }]
  const run = { path: '.github/workflows/trainpilot-persistent-signing.yml', status: 'completed',
    conclusion: 'success', event, head_branch: 'main', head_repository: { full_name: 'owner/repo' }, head_sha: 'abc' }
  const github = { rest: { actions: { getWorkflowRun: async () => ({ data: run }),
    listJobsForWorkflowRun: jobs, listWorkflowRunArtifacts: assets },
    repos: { compareCommitsWithBasehead: async () => ({ data: { status: 'identical' } }) } },
    paginate: async rows => rows }
  await identify(github, { repo: { owner: 'owner', repo: 'repo' }, eventName: trigger },
    { notice: () => {}, setOutput: (k,v) => { output[k] = v } }, { env: { SIGNING_RUN_ID: '123' } })
  return output
}
for (const event of ['workflow_run', 'workflow_dispatch']) {
  test(event + ' deliberately skipped AAB', async () => assert.deepEqual(await check(event, [apk]), {}))
  test(event + ' full pair', async () => assert.equal((await check(event, [apk, aab], false)).artifact_ids, '1,2'))
}
test('reject incomplete, expired, duplicate or explicitly requested incomplete release', async () => {
  for (const args of [[[apk], false], [[apk, {...aab, expired:true}]], [[apk, apk]], [[]], [[apk], true, 'workflow_dispatch']])
    await assert.rejects(check('workflow_run', ...args), /Expected both unique/)
})
