import http from "node:http";
import { createDatabase, hashPassword, verifyPassword } from "./db.js";
import { signJwt, verifyJwt } from "./jwt.js";

const SUPPORTED_CURRENCIES = new Set(["VND", "USD", "EUR", "JPY", "SGD", "AUD"]);
const SUPPORTED_TYPES = new Set(["EXPENSE", "INCOME"]);

function sendJson(res, statusCode, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(statusCode, {
    "Content-Type": "application/json; charset=utf-8",
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET,POST,PUT,PATCH,DELETE,OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type,Authorization"
  });
  res.end(body);
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    let raw = "";
    req.on("data", chunk => {
      raw += chunk;
      if (raw.length > 2 * 1024 * 1024) {
        reject(new Error("Payload too large"));
        req.destroy();
      }
    });
    req.on("end", () => {
      if (!raw.trim()) return resolve({});
      try {
        resolve(JSON.parse(raw));
      } catch {
        reject(new Error("Invalid JSON body"));
      }
    });
    req.on("error", reject);
  });
}

function serializeTx(row) {
  return {
    id: row.id,
    clientId: row.client_id,
    merchant: row.merchant,
    amount: row.amount,
    currencyCode: row.currency_code,
    type: row.type,
    category: row.category,
    dateEpochMillis: row.date_epoch_millis,
    note: row.note,
    scannedFromReceipt: Boolean(row.scanned_from_receipt),
    updatedAtEpochMillis: row.updated_at,
    deleted: Boolean(row.deleted)
  };
}

function getAuthenticatedUser(req, db) {
  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) return null;
  const token = authHeader.slice(7).trim();
  const payload = verifyJwt(token);
  if (!payload || !payload.sub) return null;
  return db
    .prepare("SELECT id, email, display_name, default_currency, monthly_budget_usd, created_at FROM users WHERE id = ?")
    .get(payload.sub);
}

function validateTransactionInput(body) {
  const merchant = String(body.merchant || "").trim();
  const amount = Number(body.amount);
  const currencyCode = String(body.currencyCode || "VND").toUpperCase();
  const type = String(body.type || "EXPENSE").toUpperCase();
  const category = String(body.category || "OTHER").toUpperCase();
  const dateEpochMillis = Number(body.dateEpochMillis || Date.now());
  const note = String(body.note || "").trim();
  const scannedFromReceipt = body.scannedFromReceipt ? 1 : 0;
  const clientId = body.clientId ? String(body.clientId).trim() : null;

  if (!merchant) return { error: "merchant is required" };
  if (!Number.isFinite(amount) || amount <= 0) return { error: "amount must be a positive number" };
  if (!SUPPORTED_CURRENCIES.has(currencyCode)) return { error: `unsupported currencyCode: ${currencyCode}` };
  if (!SUPPORTED_TYPES.has(type)) return { error: `unsupported type: ${type}` };

  return {
    value: {
      clientId,
      merchant,
      amount,
      currencyCode,
      type,
      category,
      dateEpochMillis: Number.isFinite(dateEpochMillis) ? Math.trunc(dateEpochMillis) : Date.now(),
      note,
      scannedFromReceipt
    }
  };
}

export function createAppServer({ dbPath } = {}) {
  const db = createDatabase(dbPath);

  const server = http.createServer(async (req, res) => {
    try {
      const url = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);
      const pathname = url.pathname;
      const method = (req.method || "GET").toUpperCase();

      if (method === "OPTIONS") {
        res.writeHead(204, {
          "Access-Control-Allow-Origin": "*",
          "Access-Control-Allow-Methods": "GET,POST,PUT,PATCH,DELETE,OPTIONS",
          "Access-Control-Allow-Headers": "Content-Type,Authorization"
        });
        return res.end();
      }

      // Root API documentation summary
      if (method === "GET" && pathname === "/") {
        return sendJson(res, 200, {
          service: "FinSnap REST API",
          version: "1.0.0",
          database: "SQLite (node:sqlite)",
          endpoints: [
            "GET  /api/v1/health",
            "POST /api/v1/auth/register",
            "POST /api/v1/auth/login",
            "GET  /api/v1/auth/me",
            "GET  /api/v1/transactions",
            "POST /api/v1/transactions",
            "PUT  /api/v1/transactions/:id",
            "DELETE /api/v1/transactions/:id",
            "POST /api/v1/transactions/sync",
            "GET  /api/v1/settings",
            "PUT  /api/v1/settings",
            "GET  /api/v1/rates"
          ]
        });
      }

      if (method === "GET" && pathname === "/api/v1/health") {
        const userCount = db.prepare("SELECT COUNT(*) AS count FROM users").get().count;
        const txCount = db.prepare("SELECT COUNT(*) AS count FROM transactions WHERE deleted = 0").get().count;
        return sendJson(res, 200, { status: "ok", users: userCount, transactions: txCount, timestamp: Date.now() });
      }

      // Exchange rates endpoint (reads SQLite cache; optional live refresh via ?refresh=true)
      if (method === "GET" && pathname === "/api/v1/rates") {
        const shouldRefresh = url.searchParams.get("refresh") === "true";
        if (shouldRefresh) {
          try {
            const upstream = await fetch("https://open.er-api.com/v6/latest/USD");
            if (upstream.ok) {
              const json = await upstream.json();
              const upsertRate = db.prepare(`
                INSERT INTO exchange_rates (code, rate_from_usd, updated_at)
                VALUES (?, ?, ?)
                ON CONFLICT(code) DO UPDATE SET rate_from_usd = excluded.rate_from_usd, updated_at = excluded.updated_at
              `);
              const now = (json.time_last_update_unix || Math.floor(Date.now() / 1000)) * 1000;
              for (const code of SUPPORTED_CURRENCIES) {
                if (json.rates && Number.isFinite(json.rates[code])) {
                  upsertRate.run(code, json.rates[code], now);
                }
              }
            }
          } catch {
            // Keep cached SQLite rates when offline
          }
        }
        const rows = db.prepare("SELECT code, rate_from_usd, updated_at FROM exchange_rates ORDER BY code ASC").all();
        const rates = {};
        let lastUpdated = 0;
        for (const r of rows) {
          rates[r.code] = r.rate_from_usd;
          if (r.updated_at > lastUpdated) lastUpdated = r.updated_at;
        }
        return sendJson(res, 200, {
          result: "success",
          base_code: "USD",
          time_last_update_unix: Math.floor(lastUpdated / 1000),
          rates
        });
      }

      // Auth: Register
      if (method === "POST" && pathname === "/api/v1/auth/register") {
        const body = await readJsonBody(req);
        const email = String(body.email || "").trim().toLowerCase();
        const password = String(body.password || "");
        const displayName = String(body.displayName || email.split("@")[0] || "FinSnap User").trim();

        if (!email.includes("@")) return sendJson(res, 400, { error: "Valid email is required" });
        if (password.length < 6) return sendJson(res, 400, { error: "Password must be at least 6 characters" });

        const existing = db.prepare("SELECT id FROM users WHERE email = ?").get(email);
        if (existing) return sendJson(res, 409, { error: "Email is already registered" });

        const { hash, salt } = hashPassword(password);
        const now = Date.now();
        const result = db
          .prepare(
            "INSERT INTO users (email, display_name, password_hash, password_salt, default_currency, monthly_budget_usd, created_at) VALUES (?, ?, ?, ?, 'VND', 600.0, ?)"
          )
          .run(email, displayName, hash, salt, now);

        const userId = Number(result.lastInsertRowid);
        const token = signJwt({ sub: userId, email });
        return sendJson(res, 201, {
          token,
          user: { id: userId, email, displayName, defaultCurrency: "VND", monthlyBudgetUsd: 600.0 }
        });
      }

      // Auth: Login
      if (method === "POST" && pathname === "/api/v1/auth/login") {
        const body = await readJsonBody(req);
        const email = String(body.email || "").trim().toLowerCase();
        const password = String(body.password || "");

        const user = db.prepare("SELECT * FROM users WHERE email = ?").get(email);
        if (!user || !verifyPassword(password, user.password_hash, user.password_salt)) {
          return sendJson(res, 401, { error: "Invalid email or password" });
        }

        const token = signJwt({ sub: user.id, email: user.email });
        return sendJson(res, 200, {
          token,
          user: {
            id: user.id,
            email: user.email,
            displayName: user.display_name,
            defaultCurrency: user.default_currency,
            monthlyBudgetUsd: user.monthly_budget_usd
          }
        });
      }

      // Protected routes below require Bearer JWT
      const user = getAuthenticatedUser(req, db);
      if (!user) {
        return sendJson(res, 401, { error: "Authentication required" });
      }

      if (method === "GET" && pathname === "/api/v1/auth/me") {
        return sendJson(res, 200, {
          id: user.id,
          email: user.email,
          displayName: user.display_name,
          defaultCurrency: user.default_currency,
          monthlyBudgetUsd: user.monthly_budget_usd
        });
      }

      // Settings
      if (method === "GET" && pathname === "/api/v1/settings") {
        return sendJson(res, 200, {
          defaultCurrency: user.default_currency,
          monthlyBudgetUsd: user.monthly_budget_usd
        });
      }

      if (method === "PUT" && pathname === "/api/v1/settings") {
        const body = await readJsonBody(req);
        const nextCurrency = String(body.defaultCurrency || user.default_currency).toUpperCase();
        const nextBudget = Number(body.monthlyBudgetUsd ?? user.monthly_budget_usd);
        if (!SUPPORTED_CURRENCIES.has(nextCurrency)) {
          return sendJson(res, 400, { error: `unsupported currency: ${nextCurrency}` });
        }
        if (!Number.isFinite(nextBudget) || nextBudget < 10) {
          return sendJson(res, 400, { error: "monthlyBudgetUsd must be >= 10" });
        }
        db.prepare("UPDATE users SET default_currency = ?, monthly_budget_usd = ? WHERE id = ?").run(
          nextCurrency,
          nextBudget,
          user.id
        );
        return sendJson(res, 200, { defaultCurrency: nextCurrency, monthlyBudgetUsd: nextBudget });
      }

      // List transactions (supports ?since=<epochMillis> incremental sync)
      if (method === "GET" && pathname === "/api/v1/transactions") {
        const since = Number(url.searchParams.get("since") || 0);
        const rows = since > 0
          ? db
              .prepare("SELECT * FROM transactions WHERE user_id = ? AND updated_at > ? ORDER BY date_epoch_millis DESC, id DESC")
              .all(user.id, since)
          : db
              .prepare("SELECT * FROM transactions WHERE user_id = ? AND deleted = 0 ORDER BY date_epoch_millis DESC, id DESC")
              .all(user.id);
        return sendJson(res, 200, { items: rows.map(serializeTx), serverTimeMillis: Date.now() });
      }

      // Create transaction
      if (method === "POST" && pathname === "/api/v1/transactions") {
        const body = await readJsonBody(req);
        const { error, value } = validateTransactionInput(body);
        if (error) return sendJson(res, 400, { error });

        const now = Date.now();
        const result = db
          .prepare(`
            INSERT INTO transactions
              (user_id, client_id, merchant, amount, currency_code, type, category, date_epoch_millis, note, scanned_from_receipt, updated_at, deleted)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
            ON CONFLICT(user_id, client_id) WHERE client_id IS NOT NULL DO UPDATE SET
              merchant = excluded.merchant,
              amount = excluded.amount,
              currency_code = excluded.currency_code,
              type = excluded.type,
              category = excluded.category,
              date_epoch_millis = excluded.date_epoch_millis,
              note = excluded.note,
              scanned_from_receipt = excluded.scanned_from_receipt,
              updated_at = excluded.updated_at,
              deleted = 0
          `)
          .run(
            user.id,
            value.clientId,
            value.merchant,
            value.amount,
            value.currencyCode,
            value.type,
            value.category,
            value.dateEpochMillis,
            value.note,
            value.scannedFromReceipt,
            now
          );

        const row = value.clientId
          ? db.prepare("SELECT * FROM transactions WHERE user_id = ? AND client_id = ?").get(user.id, value.clientId)
          : db.prepare("SELECT * FROM transactions WHERE id = ? AND user_id = ?").get(Number(result.lastInsertRowid), user.id);

        return sendJson(res, 201, serializeTx(row));
      }

      // Batch offline-first sync (push local pending changes + pull updates since lastSync)
      if (method === "POST" && pathname === "/api/v1/transactions/sync") {
        const body = await readJsonBody(req);
        const changes = Array.isArray(body.changes) ? body.changes : [];
        const since = Number(body.lastSyncEpochMillis || 0);
        const now = Date.now();

        const upsertStmt = db.prepare(`
          INSERT INTO transactions
            (user_id, client_id, merchant, amount, currency_code, type, category, date_epoch_millis, note, scanned_from_receipt, updated_at, deleted)
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          ON CONFLICT(user_id, client_id) WHERE client_id IS NOT NULL DO UPDATE SET
            merchant = excluded.merchant,
            amount = excluded.amount,
            currency_code = excluded.currency_code,
            type = excluded.type,
            category = excluded.category,
            date_epoch_millis = excluded.date_epoch_millis,
            note = excluded.note,
            scanned_from_receipt = excluded.scanned_from_receipt,
            updated_at = excluded.updated_at,
            deleted = excluded.deleted
        `);

        let accepted = 0;
        for (const item of changes) {
          const { error, value } = validateTransactionInput(item);
          if (error || !value.clientId) continue;
          const deletedFlag = item.deleted ? 1 : 0;
          upsertStmt.run(
            user.id,
            value.clientId,
            value.merchant,
            value.amount,
            value.currencyCode,
            value.type,
            value.category,
            value.dateEpochMillis,
            value.note,
            value.scannedFromReceipt,
            now,
            deletedFlag
          );
          accepted += 1;
        }

        const rows = since > 0
          ? db.prepare("SELECT * FROM transactions WHERE user_id = ? AND updated_at > ? ORDER BY date_epoch_millis DESC").all(user.id, since)
          : db.prepare("SELECT * FROM transactions WHERE user_id = ? AND deleted = 0 ORDER BY date_epoch_millis DESC").all(user.id);

        return sendJson(res, 200, {
          accepted,
          serverTimeMillis: now,
          items: rows.map(serializeTx)
        });
      }

      // Update / Delete by ID
      const txMatch = pathname.match(/^\/api\/v1\/transactions\/(\d+)$/);
      if (txMatch) {
        const txId = Number(txMatch[1]);
        const existing = db.prepare("SELECT * FROM transactions WHERE id = ? AND user_id = ?").get(txId, user.id);
        if (!existing || existing.deleted) {
          return sendJson(res, 404, { error: "Transaction not found" });
        }

        if (method === "PUT") {
          const body = await readJsonBody(req);
          const { error, value } = validateTransactionInput({ ...serializeTx(existing), ...body });
          if (error) return sendJson(res, 400, { error });
          const now = Date.now();
          db.prepare(`
            UPDATE transactions
            SET merchant = ?, amount = ?, currency_code = ?, type = ?, category = ?, date_epoch_millis = ?, note = ?, scanned_from_receipt = ?, updated_at = ?
            WHERE id = ? AND user_id = ?
          `).run(
            value.merchant,
            value.amount,
            value.currencyCode,
            value.type,
            value.category,
            value.dateEpochMillis,
            value.note,
            value.scannedFromReceipt,
            now,
            txId,
            user.id
          );
          const updated = db.prepare("SELECT * FROM transactions WHERE id = ?").get(txId);
          return sendJson(res, 200, serializeTx(updated));
        }

        if (method === "DELETE") {
          db.prepare("UPDATE transactions SET deleted = 1, updated_at = ? WHERE id = ? AND user_id = ?").run(
            Date.now(),
            txId,
            user.id
          );
          return sendJson(res, 200, { deleted: true, id: txId });
        }
      }

      return sendJson(res, 404, { error: `Route not found: ${method} ${pathname}` });
    } catch (err) {
      return sendJson(res, 500, { error: err.message || "Internal server error" });
    }
  });

  return { server, db };
}

// Boot directly when executed via `npm start`
const isDirectRun = process.argv[1] && process.argv[1].endsWith("server.js");
if (isDirectRun) {
  const port = Number(process.env.PORT || 8080);
  const { server } = createAppServer();
  server.listen(port, "0.0.0.0", () => {
    console.log(`FinSnap API running at http://localhost:${port}`);
    console.log(`Android Emulator URL: http://10.0.2.2:${port}/api/v1/`);
  });
}
