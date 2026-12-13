"""SQLite persistence and explainable keyword matching for campus reports."""
import base64
import os
import re
import sqlite3
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DB = Path(os.environ.get('LOST_FOUND_DB', ROOT / 'lost_found.db'))
CATEGORIES = {'Electronics', 'Documents', 'Accessories', 'Books', 'Other'}


def words(value):
    return set(re.findall(r'\w+', value.lower())) - {'a', 'an', 'the', 'in', 'at', 'of', 'and', 'on', 'near'}


def similarity(left, right):
    a, b = words(left), words(right)
    return len(a & b) / len(a | b) if a and b else 0


def score(a, b):
    return round(100 * (0.35 * similarity(a['title'], b['title']) +
                        0.25 * similarity(a['location'], b['location']) +
                        0.20 * similarity(a['description'], b['description']) +
                        0.20 * (a['category'] == b['category'])))


def emit(values):
    print('\t'.join(base64.b64encode(str(v).encode('utf-8')).decode('ascii') for v in values))


def main(args):
    if not args:
        raise ValueError('Missing command')
    with sqlite3.connect(DB, timeout=5) as db:
        db.row_factory = sqlite3.Row
        db.executescript((ROOT / 'schema.sql').read_text(encoding='utf-8'))
        command, *params = args
        if command == 'add':
            kind, title, category, location, description = params
            title, location, description = (s.strip() for s in (title, location, description))
            if kind not in {'LOST', 'FOUND'} or category not in CATEGORIES or not 1 <= len(title) <= 100 or not 1 <= len(location) <= 120 or len(description) > 500:
                raise ValueError('Invalid report fields')
            db.execute('INSERT INTO items(kind,title,category,location,description) VALUES(?,?,?,?,?)', (kind,title,category,location,description))
        elif command == 'list':
            for row in db.execute('SELECT * FROM items ORDER BY id DESC'):
                emit(row)
        elif command == 'resolve':
            db.execute("UPDATE items SET status='RESOLVED' WHERE id=? AND status='OPEN'", (int(params[0]),))
        elif command == 'matches':
            item = db.execute("SELECT * FROM items WHERE id=? AND status='OPEN'", (int(params[0]),)).fetchone()
            if item:
                candidates = db.execute("SELECT * FROM items WHERE status='OPEN' AND kind<>?", (item['kind'],)).fetchall()
                ranked = sorted(((score(item, row), row) for row in candidates), key=lambda pair: (-pair[0], pair[1]['id']))
                for match_score, row in ranked[:10]:
                    if match_score >= 30:
                        emit([*row, match_score])
        else:
            raise ValueError('Unknown command')


if __name__ == '__main__':
    try:
        main(sys.argv[1:])
    except (ValueError, sqlite3.Error) as exc:
        print(str(exc), file=sys.stderr)
        sys.exit(1)
