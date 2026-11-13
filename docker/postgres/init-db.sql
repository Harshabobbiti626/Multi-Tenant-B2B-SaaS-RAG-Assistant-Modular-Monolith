-- Initialization script for PostgreSQL with pgvector and Row-Level Security
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "vector";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";

-- Create App Schema
CREATE SCHEMA IF NOT EXISTS app;

-- Ensure vector extension is accessible
GRANT ALL ON SCHEMA public TO postgres;
GRANT ALL ON SCHEMA app TO postgres;

