#!/usr/bin/env bash
set -uo pipefail

label=${1:?usage: gradle-with-summary.sh LABEL COMMAND [ARGS...]}
shift
log_file="${RUNNER_TEMP:-${TMPDIR:-/tmp}}/gradle-${GITHUB_JOB:-job}-${GITHUB_RUN_ATTEMPT:-1}-${RANDOM}.log"

"$@" 2>&1 | tee "$log_file"
command_status=${PIPESTATUS[0]}
if (( command_status != 0 )); then
  diagnostics=$(grep -E '(^FAILURE:|^What went wrong:|Execution failed for task|> Task .* FAILED|^e: .*:[0-9]+:[0-9]+:|(^|[[:space:]])error:|Unresolved reference|Could not (resolve|find)|No matching variant|There were failing tests)' "$log_file" | tail -n 24 || true)
  if [[ -z "$diagnostics" ]]; then
    diagnostics="Gradle command failed with exit code ${command_status}; no recognized diagnostic line was emitted."
  fi
  # Keep failure summaries useful without copying arbitrary build output or credential-like values.
  diagnostics=$(printf '%s\n' "$diagnostics" | sed -E 's/(password|secret|token|api[_-]?key|authorization|credential)([=: ]+)[^[:space:]\"]+/\1\2[REDACTED]/Ig')

  summary=${GITHUB_STEP_SUMMARY:-}
  if [[ -n "$summary" ]]; then
    {
      printf '### Android Gradle failure: %s\n\n' "$label"
      printf 'Command: `%s` (exit %s)\n\n' "$*" "$command_status"
      printf '```text\n%s\n```\n' "$diagnostics"
    } >> "$summary"
  fi

  # Workflow annotations are available through GitHub's Checks API even when log archives
  # cannot be downloaded. Escape the GitHub workflow-command delimiters before emitting.
  annotation=$(printf '%s' "$diagnostics" | sed -e 's/%/%25/g' -e 's/\r/%0D/g' -e ':a;N;$!ba;s/\n/%0A/g')
  printf '::error title=Gradle diagnostics (%s)::%s\n' "$label" "$annotation"
fi
exit "$command_status"
