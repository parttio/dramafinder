---
name: codebase-cleanup
description: Clean up a codebase in one small, behaviour-preserving PR. Use for the weekly cleanup, or when asked to simplify code, remove duplication, or remove hacks and workarounds.
---

# Codebase cleanup

Each run ships **one theme**: a single idea a reviewer can hold in their head, such as "one reflection helper instead of four". Behaviour and public API stay the same. A run that finds nothing worth a review ends with "nothing this week", and that is a good result.

## 1. Check the ground

- Read the repo's agent instructions (`AGENTS.md` / `CLAUDE.md`) and every ADR.
- List open PRs and the files they touch. Leave those files alone.
- If the previous cleanup PR is still open, finish that one (reviews, CI, conflicts) and stop there.
- Read the cleanup backlog if you were given one. It holds candidates, and rejections not to propose again.

Done when you can name the files that are off limits.

## 2. Find candidates

Make two passes over the codebase, looking first at files changed since the last cleanup.

**Architecture.** Follow step 1 ("Explore") of [`improve-codebase-architecture`](../improve-codebase-architecture/SKILL.md) to find shallow modules and leaky seams. The Skill tool can't start that skill, so read the file. Its report and grilling steps need a person: in an unattended run, skip them, and treat each finding as a candidate.

**Hacks and duplication.** Search for:

| Look for | Usual fix |
| --- | --- |
| The same block in several classes | One shared helper, package-private or internal |
| A hand-written copy of something the framework or the repo already offers | Call the original |
| Fixed sleeps in tests | A retrying assertion on the state being waited for |
| A workaround for an upstream bug | Remove it if the version in use has the fix |
| Swallowed exceptions, unexplained retries, magic timeouts | Handle the cause, or name the constant and say why |
| Dead code, stale TODOs, unused parameters | Delete |
| Code that breaks a rule in the repo's own instructions | Follow the rule |

**Prove it is a hack before touching it.** Read the comment beside it, `git log -S` / `git blame` for the commit and its issue, and the ADRs. Code that looks odd often has a written reason. If the reason still holds, keep the code and record it as rejected. For a workaround, prove the reason is gone: remove it and run the test that covers it. With no such test, write one that fails without the workaround on the old behaviour, or leave it.

Done when each candidate has a file and line, the reason it exists, and a verdict: do, ask or reject.

## 3. Pick one

Prefer the candidate that removes the most to understand for the least to review. Aim for under about 200 changed lines, not counting generated files. Put the others in the backlog.

These go to the maintainer as a question, never straight into a PR:

- a change to public API: signature, visibility, exception type, or removing something deprecated
- a change to behaviour users can observe, including timing and matching rules
- anything that contradicts an ADR
- an architecture finding that moves a seam or reshapes a module. Offer the strongest one per run; once the maintainer picks it, continue with step 3 ("Grilling loop") of `improve-codebase-architecture`

Ask with a visual, not paragraphs: short **before** and **after** snippets side by side, one **alternative**, and one line on the **impact** for callers' code and the API. Recommend one.

## 4. Change it

- Run the tests that cover the code first, so you know they pass before you change it.
- Edit in small steps. Keep existing tests as they are: a cleanup that needs a test's expectation changed is a behaviour change, so go back to step 3. Replacing a sleep with a wait is fine.
- Keep comments that explain why. Match the surrounding style.
- Once the change works, call the Skill tool with "simplify" on the diff (a skill built into Claude Code; without it, review the diff yourself for reuse and needless code). Keep only fixes that stay inside the theme.
- Regenerate generated files when the repo says so. An unexpected diff in a generated API reference means the public API moved.

Done when the covering tests pass, then the full build that CI runs passes once. For a changed wait, also run that test 5 times in a row.

## 5. Open the PR

One PR, following the repo's commit conventions and the `pr` skill. The body also holds:

- one sentence on what is simpler now
- a before/after snippet of the main change
- why the old code existed, with the commit or issue
- what ran and its result
- "No public API or behaviour change"

Never merge it yourself.

## 6. Update the backlog

If you were given a backlog, move the finished item out, add new candidates with file and line, and add rejections with their reason. Otherwise list them in your reply.

## In dramafinder

- `mvn -B -Pit verify` is the CI build. One class: `mvn -Pit -Dit.test=MyViewIT verify`. If `./mvnw` fails with a missing `MavenWrapperMain`, use `mvn`.
- Everything `public` or `protected` under `src/main` is API that other projects compile against.
- Grid internals such as `_getColumns()` are allowed by ADR 0002; they are not hacks.
- `forRemoval` members stay until the 3.0 release.
- The repository is public: keep private details out of commits and PRs, and say the PR is AI generated.
