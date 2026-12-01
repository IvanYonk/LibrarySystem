/* Подготовка на PostgreSQL (изпълнете като администратор):
   psql -U postgres -v AppPassword='<парола>' -f database/00_create_database.sql
   Създава само липсващите обекти; таблиците се създават от Flyway.
*/
\set ON_ERROR_STOP on
SELECT format('CREATE ROLE library_app LOGIN PASSWORD %L', :'AppPassword')
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'library_app')
\gexec
SELECT 'CREATE DATABASE "LibraryDb" OWNER library_app ENCODING ''UTF8'''
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'LibraryDb')
\gexec
SELECT 'CREATE DATABASE "LibraryDb_Test" OWNER library_app ENCODING ''UTF8'''
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'LibraryDb_Test')
\gexec
