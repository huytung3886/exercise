# training-api

Base BE của khoá đào tạo (Spring Boot 3.5, Java 21, MariaDB, JPA). Hướng dẫn đầy đủ ở [../README.md](../README.md).

```powershell
copy .env.example .env
docker compose up -d
.\gradlew.bat bootRun --args='--spring.profiles.active=local'
.\gradlew.bat spotlessApply build
```
