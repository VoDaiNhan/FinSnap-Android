import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import { createAppServer } from "../src/server.js";

let server;
let baseUrl;
let token;

before(async () => {
  const app = createAppServer({ dbPath: ":memory:" });
  server = app.server;
  await new Promise(resolve => server.listen(0, "127.0.0.1", resolve));
  const { port } = server.address();
  baseUrl = `http://127.0.0.1:${port}`;
});

after(async () => {
  await new Promise(resolve => server.close(resolve));
});

async function api(path, options = {}) {
  const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
  const res = await fetch(`${baseUrl}${path}`, { ...options, headers });
  const data = await res.json();
  return { status: res.status, data };
}

test("GET /api/v1/health and /api/v1/rates return ok", async () => {
  const health = await api("/api/v1/health");
  assert.equal(health.status, 200);
  assert.equal(health.data.status, "ok");

  const rates = await api("/api/v1/rates");
  assert.equal(rates.status, 200);
  assert.equal(rates.data.base_code, "USD");
  assert.ok(rates.data.rates.VND > 1000);
});

test("Auth: register, reject duplicate, login, and reject missing token", async () => {
  const unauth = await api("/api/v1/transactions");
  assert.equal(unauth.status, 401);

  const reg = await api("/api/v1/auth/register", {
    method: "POST",
    body: JSON.stringify({ email: "fresher@finsnap.dev", password: "password123", displayName: "Minh" })
  });
  assert.equal(reg.status, 201);
  assert.ok(reg.data.token);

  const dup = await api("/api/v1/auth/register", {
    method: "POST",
    body: JSON.stringify({ email: "fresher@finsnap.dev", password: "password123" })
  });
  assert.equal(dup.status, 409);

  const login = await api("/api/v1/auth/login", {
    method: "POST",
    body: JSON.stringify({ email: "fresher@finsnap.dev", password: "password123" })
  });
  assert.equal(login.status, 200);
  token = login.data.token;
});

test("Transactions CRUD + offline batch sync + settings", async () => {
  const auth = { Authorization: `Bearer ${token}` };

  const created = await api("/api/v1/transactions", {
    method: "POST",
    headers: auth,
    body: JSON.stringify({
      clientId: "local-100",
      merchant: "Highlands Coffee",
      amount: 69000,
      currencyCode: "VND",
      type: "EXPENSE",
      category: "FOOD",
      scannedFromReceipt: true
    })
  });
  assert.equal(created.status, 201);
  const txId = created.data.id;

  const updated = await api(`/api/v1/transactions/${txId}`, {
    method: "PUT",
    headers: auth,
    body: JSON.stringify({ amount: 75000, note: "Extra shot" })
  });
  assert.equal(updated.status, 200);
  assert.equal(updated.data.amount, 75000);

  const sync = await api("/api/v1/transactions/sync", {
    method: "POST",
    headers: auth,
    body: JSON.stringify({
      lastSyncEpochMillis: 0,
      changes: [
        {
          clientId: "local-101",
          merchant: "GrabCar",
          amount: 112000,
          currencyCode: "VND",
          type: "EXPENSE",
          category: "TRANSPORT"
        }
      ]
    })
  });
  assert.equal(sync.status, 200);
  assert.equal(sync.data.accepted, 1);
  assert.equal(sync.data.items.length, 2);

  const settings = await api("/api/v1/settings", {
    method: "PUT",
    headers: auth,
    body: JSON.stringify({ defaultCurrency: "USD", monthlyBudgetUsd: 900 })
  });
  assert.equal(settings.status, 200);
  assert.equal(settings.data.monthlyBudgetUsd, 900);

  const deleted = await api(`/api/v1/transactions/${txId}`, { method: "DELETE", headers: auth });
  assert.equal(deleted.status, 200);

  const list = await api("/api/v1/transactions", { headers: auth });
  assert.equal(list.data.items.length, 1);
  assert.equal(list.data.items[0].merchant, "GrabCar");
});
