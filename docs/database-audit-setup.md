# Database schema audit — no local setup required

This workflow allows an owner to run the repository's **read-only required-schema check** on GitHub Actions. It does not need a developer laptop, local `.env` file, schema dump upload, or production credentials.

## Owner setup in GitHub

1. In [Neon Console](https://console.neon.tech/), open the Madina Solution project and create an isolated audit/staging branch. Do not promote it or point production traffic at it. Neon branching documentation: <https://neon.tech/docs/guides/branching>.
2. Copy the connection string for the **staging branch only**. Do not paste it in chat, issues, logs, or source files.
3. Open [GitHub Actions Environments](https://github.com/Madina-Solution/madina-solution/settings/environments) and create an environment named `staging-db-audit`.
4. Protect that environment: add a required reviewer if another approver is available, then allow only `arena/9aeaa959-madina-solution`. Add `main` only if you later intend to dispatch the audit from `main`.
5. Add an environment secret named `STAGING_DATABASE_URL` containing the staging branch connection string. Never add the production URL under this name.
6. Ensure the workflow changes are present on GitHub, then go to **Actions → Staging database schema audit → Run workflow**, select the reviewed ref, and check `confirm_staging_only`.

Workflow definition: `.github/workflows/staging-db-audit.yml`. GitHub requires a `workflow_dispatch` workflow to exist on the default branch before it can be manually dispatched, so this workflow-only change must be reviewed and merged before the audit can run. Merging to `main` may trigger Vercel's production deployment integration; obtain owner approval before merging, even though this PR contains no application or database change.

## What the workflow does

- Runs only on a manual dispatch, the current reviewed branch or `main`, and an affirmative staging-only confirmation.
- Uses the protected `staging-db-audit` GitHub Environment.
- Installs dependencies without exposing `STAGING_DATABASE_URL` to install steps.
- Injects the secret only into `npm run validate:db-schema`.
- Queries database metadata and required columns; it does not issue DDL, seed, backfill, read table rows, or change data.
- Reports pass/fail and missing required columns. It is a narrow contract check, not a complete data-quality, table-count, index-performance, or migration test.

The first run is intentionally blocked until the protected environment and staging-only secret exist. If the GitHub branch is not yet updated with the workflow, include it in the open PR first. Do not use `npm run db:sync` or `npm run db:migrate` for this read-only audit.
