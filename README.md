## 10. User yaradın, passport əlavə edin, GET /api/users/{id} ilə passportun gəldiyini göstərin.
![1.1UserSavePassport](images/10.1UserSavePassport.jpg)
![1.2UserById](images/10.2UserById.jpg)

## 11. Bazada users.gender_id sütununda 1/2 yazıldığını pgAdmin/DBeaver ilə göstərin.
![Gender_id](images/11.Gender_Id.jpg)

## 12. Passportu silin – passports cədvəlində sətrin silindiyini göstərin (orphanRemoval).
![DeletePassport1](images/12.1DeletePassport.jpg)
![DeletePassport2](images/12.2DeletePassport.jpg)


## Tapşırıq 2: Liquibase, Second-Level Cache, Transaction Propagation və Isolation

# 1. Liquibase Əmrləri (`update`, `rollback`, `status`)
Bazanı sıfırdan qaldırmaq üçün (əvvəlki `ddl-auto: update` sxemini təmizləmək):
### ```bash
docker compose down -v
docker compose up -d

./gradlew update
./gradlew status
./gradlew rollbackCount -PliquibaseCommandRollbackCount=1
./gradlew rollbackTag -PliquibaseCommandTag=v1.0

# Cache Endpoint-ləri
GET /test-demo/api/cache/stats — L2 və query cache statistikası
DELETE /test-demo/api/cache — bütün L2 cache-i təmizləyir
DELETE /test-demo/api/cache/{region} — seçilmiş region-u və ya entity-ni təmizləyir
DELETE /test-demo/api/cache/stats — statistikanı sıfırlayır

# Isolation Demo Skripti
chmod +x scripts/isolation-demo.sh
./scripts/isolation-demo.sh
D1 (READ_COMMITTED) işləyərkən ayrı terminaldan departamentdəki işçinin maaşını PUT /test-demo/api/employees/{id} ilə dəyişin.

# Suallar və Cavablar
## Liquibase
### databasechangeloglock nə üçündür? Eyni anda bir neçə prosesin miqrasiya işlədib sxemi pozmasının qarşısını alır. Proses başlayanda kilid qoyur, bitəndə açır.
### Komanda işində ddl-auto: update niyə risklidir və Liquibase nəyi həll edir? ddl-auto: update mühitlər arası fərqli və nəzarətsiz dəyişikliklər edir, tarixçə və rollback saxlamır. Liquibase dəyişiklikləri changeSet və checksum ilə versiyalaşdırır.


# Second-Level Cache
### First-level və second-level cache fərqi və ömrü: First-level (PersistenceContext) tək session/tranzaksiya ömürlüdür. Second-level (SessionFactory) bütün session-lar arasında paylaşılır və TTL/eviction qaydalarına görə yaşayır.

### READ_ONLY, NONSTRICT_READ_WRITE, READ_WRITE fərqi; Book üçün niyə NONSTRICT_READ_WRITE? READ_ONLY dəyişməyən məlumat üçündür; READ_WRITE daha güclü sinxron/kilid nəzarəti ilə işləyir; NONSTRICT_READ_WRITE nadir dəyişən oxuma-yönümlü məlumatlarda (məsələn, Book) daha sürətlidir və yenilənmədən sonra cache-i təmizləyir.

### Query cache niyə tək işləmir və entity cache olmadan nə olur? Query cache yalnız nəticə id-lərini və timestamp-i saxlayır; entity-lər entity cache-dən (və ya bazadan) gəlir. Entity cache olmayanda hər id üçün əlavə SELECT gedə bilər.

# Transaction Propagation
### REQUIRES_NEW nə vaxt connection pool-u tükəndirə bilər? Xarici tranzaksiya açıq qalarkən daxildə ikinci connection açdığı üçün yüksək paralel yükdə və ya uzun əməliyyatlarda pool tez dolar.
### Checked exception default rollback edirmi? rollbackFor nə vaxt lazımdır? Xeyr, default yalnız RuntimeException və Error rollback edir. Checked exception-larda @Transactional(rollbackFor = ...) lazımdır.
### C1-də daxili metod exception atıb, xarici onu catch edib udsa nə olar? Tranzaksiya rollback-only qalır və commit zamanı UnexpectedRollbackException atılır.

# Isolation Levels
### PostgreSQL-də READ_UNCOMMITTED niyə READ_COMMITTED kimi işləyir? MVCC səbəbindən commit olunmamış sətirlər görünmür, ona görə dirty read baş vermir.
### PostgreSQL REPEATABLE_READ ANSI standartından nə ilə güclüdür? Snapshot isolation istifadə etdiyi üçün eyni tranzaksiyada phantom read-in qarşısını alır.
### D2-ni isolation dəyişmədən necə həll etmək olar? @Version (optimistic lock) konfliktdə xəta atıb bloklamadan işləyir; PESSIMISTIC_WRITE sətri kilidləyir, amma gözləmə/deadlock riski yarada bilər.


# Tapşırıq 24

# Təhvil xülasəsi
Autentifikasiya və avtorizasiya: JwtAuthenticationFilter, RestAuthenticationEntryPoint, RestAccessDeniedHandler və SecurityConfig vasitəsilə stateless JWT axını və rol əsaslı giriş nəzarəti (ADMIN, MANAGER, USER) qurulub.

Refresh token və sessiya idarəetməsi: Refresh tokenlər SHA-256 hash şəklində refresh_tokens cədvəlində saxlanılır; hər yeniləmədə token rotation tətbiq olunur, ləğv edilmiş tokenin təkrar istifadəsi aşkarlandıqda sessiya bağlanır, köhnə/vaxtı bitmiş tokenlər isə scheduled job ilə təmizlənir.

Endpoint-lər: Qeydiyyat (/api/auth/register), giriş (/api/auth/login), token yeniləmə (/api/auth/refresh), çıxış (/api/auth/logout, /api/auth/logout-all) və aktiv sessiyaların siyahılanması/ləğvi (/api/auth/sessions) əlavə edilib.

Baza və konfiqurasiya: Cədvəl dəyişiklikləri Liquibase changeset-ləri ilə idarə olunur (ddl-auto: validate); JWT_SECRET və ADMIN_PASSWORD mühit dəyişənləri vasitəsilə ötürülür.

# Təhvil mesajı
JWT əsaslı autentifikasiya, refresh token rotation və sessiya idarəetməsi yekunlaşdırıldı və yoxlandı (register, login, refresh, logout, sessions və Liquibase sxemi). JWT_SECRET və ADMIN_PASSWORD mühit dəyişənləri təyin edilməklə tətbiq işə salına bilər.