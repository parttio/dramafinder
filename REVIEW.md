# Review instructions

DramaFinder is a library: other projects' tests call it. Failure here is a
helper that **lies** (it reports something the page doesn't show) or **hangs** (it
waits out the timeout with no useful message), in an application this
repository's test views don't imitate.

## Ask of every changed action or assertion

Trace each one through these cases, against the code it calls:

- **Replaced:** the application removes or replaces the element while the action
  runs, for example in a value-change listener. Which later call then waits on a
  detached element?
- **Rejected:** the server refuses or rewrites the value. Does the helper fail
  soon, with a message that names the value?
- **Already there:** the element is already in the target state, open or selected.
- **Several matches:** two components share a label or text. Does the lookup fail
  loudly, or act on the first one?
- **Slotted text:** a tooltip, prefix, suffix or icon adds text to the element.
- **Auto-wait off:** `AutoWait` is disabled, or the page has no Flow.
- **Browser calls:** count the calls added per action. Each is a round trip, so
  reads of one element belong in one script.
- **Upgrade:** a test that passed on the last release now fails, or the reverse.
  The PR must say so.

## Severity

- **Important:** a wrong result, a hang, a flaky wait, or an unannounced break
  for library users. Cite `file:line` and the application code that triggers it.
- **Nit:** anything else. Report at most three.
- **Pre-existing:** the change neither adds it nor makes it worse.

Leave out what CI enforces and the generated `api-reference.md` and
`agent-api-reference.md`.

Start the report with the count per severity. With no findings, say so and stop.
