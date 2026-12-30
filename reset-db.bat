@echo off
echo Reset PostgreSQL Docker container (tenant-service)...

docker rm -f ecommerce-bj-tenants-db 2>nul

docker run -d --name ecommerce-bj-tenants-db ^
-p 5437:5432 ^
-e POSTGRES_DB=ecommerce_bj_tenants ^
-e POSTGRES_USER=admin ^
-e POSTGRES_PASSWORD=admin ^
postgres:15

echo Database ready.
pause

:: Per lanciarlo da riga di comando: reset-db.bat
