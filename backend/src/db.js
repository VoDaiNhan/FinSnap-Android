import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { DatabaseSync } from "node:sqlite";

const DATA_DIR = path.resolve(process.cwd(), "data");
const DEFAULT_DB_PATH = process.env.DB_PATH || path.join(DATA_DIR, "finsnap.db");

export function createDatabase(dbPath = DEFAULT_DB_PATH) {
  if (dbPath !== ":memory:") {
    fs.mkdirSync(path.dirname(dbPath), { recursive: true });
  }
  const db = new DatabaseSync(dbPath);
  db.exec("PRAGMA journal_mode = WAL;");
  db.exec("PRAGMA foreign_keys = ON;");

  db.exec(`
    CREATE TABLE IF NOT EXISTS users (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      email TEXT UNIQUE NOT NULL,
      display_name TEXT NOT NULL,
      password_hash TEXT NOT NULL,
      password_salt TEXT NOT NULL,
      default_currency TEXT NOT NULL DEFAULT 'VND',
      monthly_budget_usd REAL NOT NULL DEFAULT 600.0,
      created_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS transactions (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      user_id INTEGER NOT NULL,
      client_id TEXT,
      merchant TEXT NOT NULL,
      amount REAL NOT NULL,
      currency_code TEXT NOT NULL,
      type TEXT NOT NULL CHECK (type IN ('EXPENSE', 'INCOME')),
      category TEXT NOT NULL,
      date_epoch_millis INTEGER NOT NULL,
      note TEXT NOT NULL DEFAULT '',
      scanned_from_receipt INTEGER NOT NULL DEFAULT 0,
      updated_at INTEGER NOT NULL,
      deleted INTEGER NOT NULL DEFAULT 0,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );

    CREATE UNIQUE INDEX IF NOT EXISTS idx_transactions_user_client
      ON transactions(user_id, client_id) WHERE client_id IS NOT NULL;

    CREATE TABLE IF NOT EXISTS exchange_rates (
      code TEXT PRIMARY KEY,
      rate_from_usd REAL NOT NULL,
      updated_at INTEGER NOT NULL
    );
  `);

  // Seed offline fallback rates so /api/v1/rates always works even without internet
  const insertRate = db.prepare(`
    INSERT OR IGNORE INTO exchange_rates (code, rate_from_usd, updated_at)
    VALUES (?, ?, ?)
  `);
  const now = Date.now();
  const fallbackRates = {
    USD: 1.0,
    VND: 25400.0,
    EUR: 0.92,
    JPY: 152.0,
    SGD: 1.34,
    AUD: 1.53
  };
  for (const [code, rate] of Object.entries(fallbackRates)) {
    insertRate.run(code, rate, now);
  }

  return db;
}

export function hashPassword(password, salt = crypto.randomBytes(16).toString("hex")) {
  const hash = crypto.scryptSync(password, salt, 64).toString("hex");
  return { hash, salt };
}

export function verifyPassword(password, storedHash, salt) {
  const derived = crypto.scryptSync(password, salt, 64);
  const stored = Buffer.from(storedHash, "hex");
  if (derived.length !== stored.length) return false;
  return crypto.timingSafeEqual(derived, stored);
}
