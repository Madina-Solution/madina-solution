import pg from "pg";

const { Client } = pg;

// Intentionally limited to catalog metadata. This script does not read business
// rows or execute DDL/DML; BEGIN READ ONLY also makes accidental writes fail.
const requiredColumns = [
  ["services", "options"],
  ["services", "process_steps"],
  ["services", "fulfillment_type"],
  ["products", "options"],
  ["products", "fulfillment_type"],
  ["order_items", "fulfillment_type"],
  ["product_pricing_tiers", "product_id"],
  ["product_pricing_tiers", "min_quantity"],
  ["product_pricing_tiers", "unit_price"],
  ["product_pricing_tiers", "is_active"],
  ["categories", "translations"],
  ["products", "translations"],
  ["services", "translations"],
  ["portfolio", "translations"],
  ["articles", "translations"],
  ["faqs", "translations"],
  ["navigation_items", "translations"],
  ["payment_methods", "type"],
  ["payment_methods", "is_active"],
  ["shipping_methods", "cost"],
  ["shipping_methods", "is_active"],
  ["orders", "payment_method_id"],
  ["orders", "shipping_method_id"],
  ["orders", "payment_proof"],
  ["payments", "provider"],
  ["payments", "status"],
  ["finance_categories", "name"],
  ["finance_categories", "type"],
  ["finance_transactions", "type"],
  ["finance_transactions", "amount"],
  ["finance_transactions", "transaction_date"],
  ["finance_transactions", "payment_id"],
];

const relevantTables = [...new Set(requiredColumns.map(([table]) => table))].sort();

function emitNotice(title, message) {
  const escape = (value) => String(value)
    .replaceAll("%", "%25")
    .replaceAll("\r", "%0D")
    .replaceAll("\n", "%0A");
  process.stdout.write(`::notice title=${escape(title)}::${escape(message)}\n`);
}

async function main() {
  if (!process.env.DATABASE_URL) {
    throw new Error("DATABASE_URL is required; no connection string was logged.");
  }

  const client = new Client({ connectionString: process.env.DATABASE_URL });
  try {
    await client.connect();
    await client.query("BEGIN READ ONLY");

    const schemasResult = await client.query(
      `SELECT nspname AS schema_name
       FROM pg_namespace
       WHERE nspname NOT IN ('pg_catalog', 'information_schema')
         AND nspname NOT LIKE 'pg_toast%'
       ORDER BY nspname`
    );
    const userSchemas = schemasResult.rows.map((row) => row.schema_name);

    const userRelationsResult = await client.query(
      `SELECT n.nspname AS schema_name,
              c.relname AS relation_name,
              CASE c.relkind
                WHEN 'r' THEN 'table'
                WHEN 'p' THEN 'partitioned table'
                WHEN 'v' THEN 'view'
                WHEN 'm' THEN 'materialized view'
                WHEN 'f' THEN 'foreign table'
                ELSE c.relkind::text
              END AS relation_type
       FROM pg_class c
       JOIN pg_namespace n ON n.oid = c.relnamespace
       WHERE n.nspname NOT IN ('pg_catalog', 'information_schema')
         AND n.nspname NOT LIKE 'pg_toast%'
         AND c.relkind IN ('r', 'p', 'v', 'm', 'f')
       ORDER BY n.nspname, c.relname`
    );
    const userRelations = userRelationsResult.rows;

    const tablesResult = await client.query(
      `SELECT table_name
       FROM information_schema.tables
       WHERE table_schema = 'public' AND table_name = ANY($1::text[])
       ORDER BY table_name`,
      [relevantTables]
    );
    const presentTables = tablesResult.rows.map((row) => row.table_name);

    const columnsResult = await client.query(
      `SELECT table_name, column_name
       FROM information_schema.columns
       WHERE table_schema = 'public' AND table_name = ANY($1::text[])
       ORDER BY table_name, ordinal_position`,
      [relevantTables]
    );
    const existingColumns = new Set(
      columnsResult.rows.map((row) => `${row.table_name}.${row.column_name}`)
    );
    const missingColumns = requiredColumns
      .map(([table, column]) => `${table}.${column}`)
      .filter((name) => !existingColumns.has(name));

    const constraintsResult = await client.query(
      `SELECT n.nspname AS schema_name,
              t.relname AS table_name,
              c.conname AS constraint_name,
              c.contype AS constraint_type,
              pg_get_constraintdef(c.oid) AS definition
       FROM pg_constraint c
       JOIN pg_class t ON t.oid = c.conrelid
       JOIN pg_namespace n ON n.oid = t.relnamespace
       WHERE n.nspname NOT IN ('pg_catalog', 'information_schema')
         AND n.nspname NOT LIKE 'pg_toast%'
         AND c.contype IN ('f', 'p', 'u', 'c')
       ORDER BY n.nspname, t.relname, c.contype, c.conname`
    );

    const indexesResult = await client.query(
      `SELECT schemaname, tablename, indexname, indexdef
       FROM pg_indexes
       WHERE schemaname NOT IN ('pg_catalog', 'information_schema')
         AND schemaname NOT LIKE 'pg_toast%'
       ORDER BY schemaname, tablename, indexname`
    );

    const journalRelation = await client.query(
      `SELECT n.nspname AS schema_name, c.relname AS table_name
       FROM pg_class c
       JOIN pg_namespace n ON n.oid = c.relnamespace
       WHERE c.relname = '__drizzle_migrations'
         AND c.relkind IN ('r', 'p')
       ORDER BY n.nspname
       LIMIT 1`
    );

    let migrationJournal = { present: false, rows: [] };
    if (journalRelation.rows.length > 0) {
      const { schema_name: schema, table_name: table } = journalRelation.rows[0];
      // Names are read from PostgreSQL's catalog and quoted as identifiers.
      const quoteIdentifier = (value) => `"${value.replaceAll('"', '""')}"`;
      const qualified = `${quoteIdentifier(schema)}.${quoteIdentifier(table)}`;
      const journalResult = await client.query(
        `SELECT id, hash, created_at FROM ${qualified} ORDER BY id`
      );
      migrationJournal = { present: true, rows: journalResult.rows };
    }

    const report = {
      readOnly: true,
      businessRowsRead: false,
      userSchemas,
      userRelations,
      tables: { expected: relevantTables, present: presentTables },
      missingRequiredColumns: missingColumns,
      migrationJournal,
      constraints: constraintsResult.rows,
      indexes: indexesResult.rows,
    };

    emitNotice(
      "Preflight: user schemas",
      userSchemas.join(", ") || "none"
    );
    emitNotice(
      "Preflight: user relations",
      JSON.stringify(userRelations)
    );
    emitNotice(
      "Preflight: tables",
      `present ${presentTables.length}/${relevantTables.length}; ${presentTables.join(", ") || "none"}`
    );
    emitNotice(
      "Preflight: missing contract columns",
      missingColumns.length ? missingColumns.join(", ") : "none"
    );
    emitNotice(
      "Preflight: migration journal",
      migrationJournal.present
        ? JSON.stringify(migrationJournal.rows)
        : "drizzle.__drizzle_migrations not found in the accessible database schemas"
    );
    emitNotice(
      "Preflight: constraints",
      JSON.stringify(constraintsResult.rows)
    );
    emitNotice(
      "Preflight: indexes",
      JSON.stringify(indexesResult.rows)
    );

    console.log("Read-only database metadata preflight completed.");
    console.log(JSON.stringify(report, null, 2));
    await client.query("COMMIT");
  } catch (error) {
    try {
      await client.query("ROLLBACK");
    } catch {}
    throw error;
  } finally {
    await client.end();
  }
}

main().catch((error) => {
  // pg errors can contain connection context. Print only a sanitized message;
  // never print DATABASE_URL or the full driver error object.
  console.error("Read-only database metadata preflight failed:", error?.message ?? "unknown error");
  process.exitCode = 1;
});
