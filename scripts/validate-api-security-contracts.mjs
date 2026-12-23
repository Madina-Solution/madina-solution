import { readFileSync } from "node:fs";
import { join } from "node:path";

const root = process.cwd();
const addressRoute = readFileSync(
  join(root, "src/app/api/account/addresses/[id]/route.ts"),
  "utf8",
);

const checks = [
  [
    "PATCH schema is explicit and strict",
    /const addressPatchSchema\s*=\s*z\.object\(\{[\s\S]*?\}\)\.strict\(\)/.test(addressRoute),
  ],
  [
    "PATCH rejects empty update bodies",
    /addressPatchSchema[\s\S]*?Object\.keys\(data\)\.length\s*>\s*0/.test(addressRoute),
  ],
  [
    "PATCH validates the request body",
    /addressPatchSchema\.safeParse\(await request\.json\(\)\)/.test(addressRoute),
  ],
  [
    "PATCH writes only validated fields",
    /\.set\(\{\s*\.\.\.parsed\.data,\s*updatedAt:\s*new Date\(\)\s*\}\)/.test(addressRoute),
  ],
  [
    "PATCH scopes updates to the authenticated owner",
    /where\(and\(eq\(addresses\.id,\s*id\),\s*eq\(addresses\.userId,\s*session\.userId\)\)\)/.test(addressRoute),
  ],
  [
    "PATCH does not spread untrusted request data into Drizzle",
    !/\.set\(\{\s*\.\.\.body/.test(addressRoute),
  ],
  [
    "DELETE remains scoped to the authenticated owner",
    /db\.delete\(addresses\)[\s\S]*?eq\(addresses\.userId,\s*session\.userId\)/.test(addressRoute),
  ],
];

const failed = checks.filter(([, passed]) => !passed);
for (const [label, passed] of checks) {
  process.stdout.write(`${passed ? "PASS" : "FAIL"} ${label}\n`);
}

if (failed.length > 0) {
  process.stderr.write(`\\n${failed.length} API security contract(s) failed.\\n`);
  process.exitCode = 1;
} else {
  process.stdout.write("\\nAddress API security contracts passed.\\n");
}
