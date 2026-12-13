CREATE TABLE IF NOT EXISTS items (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  kind TEXT NOT NULL CHECK(kind IN ('LOST','FOUND')),
  title TEXT NOT NULL CHECK(length(title) BETWEEN 1 AND 100),
  category TEXT NOT NULL CHECK(category IN ('Electronics','Documents','Accessories','Books','Other')),
  location TEXT NOT NULL CHECK(length(location) BETWEEN 1 AND 120),
  description TEXT NOT NULL CHECK(length(description) <= 500),
  status TEXT NOT NULL DEFAULT 'OPEN' CHECK(status IN ('OPEN','RESOLVED')),
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_items_status_kind ON items(status, kind, category);
