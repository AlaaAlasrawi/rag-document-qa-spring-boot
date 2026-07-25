-- Run this ONCE on your PostgreSQL database to enable pgvector
-- Connect to your database and execute:

CREATE EXTENSION IF NOT EXISTS vector;

-- That's it. One line. This gives PostgreSQL the ability to:
-- 1. Store vectors (lists of numbers)
-- 2. Compare vectors for similarity
-- 3. Index vectors for fast search
--
-- After this, Hibernate's ddl-auto=update will create the tables automatically.
