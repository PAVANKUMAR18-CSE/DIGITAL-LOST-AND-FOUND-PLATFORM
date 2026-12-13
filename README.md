# Digital Lost & Found

A small campus lost-and-found web application built with Java, SQL (SQLite), and Python. Students can report lost/found items, browse reports, find potential matches, and mark reports resolved.

## Technologies
- Java 17+: HTTP server, routing, form handling, HTML rendering and integration with the Python backend.
- SQL / SQLite: relational schema, constraints, indexed queries, INSERT, SELECT and UPDATE. Python executes parameterized SQL using the standard sqlite3 module.
- Python 3.9+: persistent storage and keyword-based matching. Matching uses weighted Jaccard similarity (title 35%, location 25%, description 20%, category 20%). Scores are heuristics, not probabilities or machine learning.
- HTML and CSS: responsive browser interface.

## Run locally
Install a JDK (17 or newer) and Python 3. No external dependencies or database installation required. Open a terminal in this folder.

Windows:
```bat
run.bat
```
Linux/macOS:
```sh
sh run.sh
```
Visit http://127.0.0.1:8080 in your browser. SQLite creates `lost_found.db` automatically. To use another port, pass it to the run script. If necessary, set the `PYTHON` environment variable to your Python executable.

## Try it
1. Report a LOST item named `Black wallet`, category Accessories, location Library, description `Black leather wallet`.
2. Add a FOUND item with the same details.
3. Select Find matches on either report; the identical details receive a score of 100.
4. Mark an item resolved and confirm it is no longer included in match results.

## Architecture
Browser → Java HTTP server → Python subprocess → SQLite database. Java receives encoded rows from Python and renders the page. SQL schema lives in `schema.sql` and SQL queries in `python/backend.py`.

## Limitations
This is a local learning prototype, not a production campus deployment. There are no user accounts, ownership checks, photo uploads, or moderation. Any local visitor can mark a report resolved. Before deploying publicly, add authentication, authorization, request-forgery protection, moderation, and a secure hosting configuration. Match scores only suggest possible items; they do not establish ownership.

## Repository structure
```
src/main/java/app/Main.java  Java application
python/backend.py           Python matching and database layer
schema.sql                  SQL schema
run.bat / run.sh            Launch scripts
```

Review and understand the code, test it yourself, and document your own changes before presenting this project as part of an application or interview. This starter was generated with AI assistance.
