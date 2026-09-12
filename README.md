# Grass Watch 🌿

GitHub 및 Solved.ac 사용자의 오늘 활동과 최근 잔디를 모니터링하는 웹 애플리케이션입니다.

## 구성

- 등록된 사용자의 오늘 GitHub/Solved.ac 활동 조회
- 최근 1년 GitHub 및 Solved.ac 잔디 시각화
- GitHub/Solved.ac ID 유효성 검사
- JWT 기반 인증
- 일반 로그인, GitHub, Google, Kakao를 각각 독립 계정으로 지원
- 모니터링 대상 그룹 관리
- Backend: Java 21, Spring Boot 4.1, Spring Security, JPA, Flyway
- Frontend: Node.js 24, Next.js 16, React 19, TypeScript
- Data: MySQL 8.4, authenticated Redis 7
- Edge: Caddy 2 (자동 HTTPS, reverse proxy, 보안 헤더)
- Delivery: Docker Compose, GitHub Actions, 헬스체크 기반 롤백

운영 환경에서는 Caddy만 80/443 포트를 공개합니다. 프런트엔드, 백엔드, MySQL, Redis는 내부 Docker 네트워크에만 연결됩니다.

## 로컬 실행 방법

### 백엔드

```powershell
cd backend
.\run-local.ps1
```

### 프런트엔드

```powershell
cd frontend
npm run dev
```

## 개발 및 검증

프런트엔드:

```bash
cd frontend
npm ci
npm run lint
npm test
npm run build
```

백엔드:

```bash
cd backend
./gradlew test bootJar --no-daemon
```

테스트 Compose를 사용할 때는 운영 데이터와 분리된 `mysql-test-data`를 사용합니다.

```bash
export DB_ROOT_PASSWORD="$(openssl rand -hex 24)"
export DB_USERNAME=grass_watch_test
export DB_PASSWORD="$(openssl rand -hex 24)"
export REDIS_PASSWORD="$(openssl rand -hex 24)"
docker compose up -d --build
docker compose ps
```

- Frontend: http://localhost:3000
- Backend: http://localhost:8080
- MySQL host port: 3307
- Redis host port: 6379

소셜 로그인을 사용하려면 `.env`에 각 OAuth provider의 client ID와 secret을 설정하고, provider 콘솔에 아래 callback URL을 등록합니다.

```text
http://localhost:8080/login/oauth2/code/github
http://localhost:8080/login/oauth2/code/google
http://localhost:8080/login/oauth2/code/kakao
```

일반 로그인 계정과 각 소셜 계정은 이메일이 같아도 서로 합쳐지지 않습니다. 계정 식별은 일반 로그인은 이메일, 소셜 로그인은 provider별 사용자 ID를 사용합니다.

## 관리자 계정 지정

관리자도 일반 사용자와 동일하게 회원가입하고 로그인합니다. 운영자가 해당 사용자의 `user_id`에 `ROLE_ADMIN` 권한을 직접 추가하면 다음 요청부터 관리자 메뉴와 문의 관리 화면에 접근할 수 있습니다.

먼저 계정 ID를 확인합니다.

```sql
SELECT id, email, login_type, provider_user_id
FROM users;
```

확인한 ID로 관리자 권한을 추가합니다. 아래 `123`을 실제 사용자 ID로 바꿉니다.

```sql
INSERT INTO user_authorities (user_id, authority)
SELECT 123, 'ROLE_ADMIN'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM users WHERE id = 123)
  AND NOT EXISTS (
      SELECT 1
      FROM user_authorities
      WHERE user_id = 123 AND authority = 'ROLE_ADMIN'
  );
```

권한을 추가하거나 해제하면 백엔드가 DB의 현재 권한을 확인해 다음 요청부터 반영합니다. 관리자 권한은 백엔드 API에서도 검사되며, 일반 사용자가 관리자 URL을 직접 입력해도 접근할 수 없습니다.

백엔드만 로컬에서 실행할 때는 PowerShell에서 아래 스크립트를 사용합니다. 이 스크립트가 루트 `.env`를 읽어 DB·JWT·OAuth 환경변수를 현재 프로세스에 주입합니다.

```powershell
.\backend\run-local.ps1
```

기본 JDBC 주소는 로컬 Compose와 같은 `localhost:3307/grass_watch`입니다. `GITHUB_*`, `GOOGLE_*`, `KAKAO_*` 값이 등록되어야 해당 소셜 로그인이 실제로 동작합니다. 로그인 화면의 세 버튼은 설정 여부와 관계없이 항상 표시됩니다.

로컬 HTTP 환경에서는 `OAUTH2_COOKIE_SECURE=false`를 사용합니다. HTTPS 운영 환경에서는 반드시 `true`로 설정해야 합니다. `FLYWAY_BASELINE_ON_MIGRATE`는 정상적으로 마이그레이션 이력이 관리되는 환경에서는 `false`로 유지하고, 기존 비어 있지 않은 데이터베이스를 Flyway에 최초 편입하는 경우에만 검토 후 일시적으로 활성화합니다.

## 테스트 Compose

테스트 스택도 비밀값을 명시적으로 요구합니다.

```bash
export DB_ROOT_PASSWORD="$(openssl rand -hex 24)"
export DB_USERNAME="grass_watch_test"
export DB_PASSWORD="$(openssl rand -hex 24)"
export REDIS_PASSWORD="$(openssl rand -hex 24)"
export JWT_SECRET="$(openssl rand -base64 48)"
docker compose -f docker-compose.test.yml down
if [ -d mysql-test-data ]; then mv mysql-test-data "mysql-test-data.backup.$(date +%s)"; fi
docker compose -f docker-compose.test.yml up -d --build --wait
```

- Frontend: `http://localhost:3001`
- Backend: `http://localhost:8081`
- MySQL: `localhost:3310`
- Redis: `localhost:6381` (비밀번호 필요)

## k6 부하 테스트

`k6-test.js`는 기본적으로 최대 50 VU를 사용하며, `K6_PROFILE=spike200`으로 최대 200 VU 테스트를 실행할 수 있습니다. 테스트 Compose에서는 부하 측정을 방해하는 사용자별 rate limit을 비활성화합니다.

여러 테스트 계정의 토큰을 VU에 분배하려면 `K6_ACCOUNTS`에 JSON 배열을 전달합니다. 계정별로 로그인해 발급받은 토큰을 VU 번호에 따라 순환 배정하며, 기존 `K6_EMAIL`·`K6_PASSWORD` 방식도 사용할 수 있습니다.

```powershell
$env:K6_BASE_URL = "http://localhost:8081"
$env:K6_PROFILE = "spike200"
$env:K6_ACCOUNTS = '[{"email":"load1@test.com","password":"비밀번호1"},{"email":"load2@test.com","password":"비밀번호2"}]'
k6 run .\k6-test.js
```

## 운영 배포 준비

1. 도메인의 A/AAAA 레코드를 서버로 연결하고 80/TCP, 443/TCP, 443/UDP를 허용합니다.
2. `.env.example`을 기준으로 서버의 `~/grass_watch/.env`를 만들고 권한을 `600`으로 제한합니다.
3. 기존 운영 DB가 있다면 반드시 MySQL 백업을 생성하고 복구 연습까지 마친 뒤 배포합니다.
   MySQL 8.0을 사용 중이면 MySQL Shell `util.checkForServerUpgrade()`를 먼저 통과시킨 뒤 8.4 LTS로 전환합니다. 8.4 데이터 디렉터리를 8.0으로 되돌리는 방식의 롤백은 지원되지 않습니다.
4. `docker compose config --quiet`로 환경 파일과 Compose를 검증합니다.
5. `docker compose pull && docker compose up -d --wait --wait-timeout 180`으로 시작합니다.
6. `https://<APP_DOMAIN>/`과 백엔드 컨테이너의 `/actuator/health/readiness`를 확인합니다.

운영 환경 파일의 주요 값:

- `APP_DOMAIN`: 프로토콜을 제외한 DNS 이름
- `MYSQL_IMAGE`: upgrade checker와 백업 검증 후 선택한 `mysql:8.4` 또는 digest 고정 이미지
- `DB_ROOT_PASSWORD`, `DB_USERNAME`, `DB_PASSWORD`
- `REDIS_PASSWORD`
- `JWT_SECRET`: Base64 디코딩 후 최소 32바이트
- `GITHUB_TOKEN`: GitHub API rate limit 완화를 위해 권장
- `BACKEND_IMAGE`, `FRONTEND_IMAGE`: 반드시 검증된 commit SHA 태그 또는 digest를 사용

Flyway는 신규 DB에 V1 스키마를 만들며, 기존 Hibernate 스키마는 version 0으로 baseline한 뒤 V1을 적용합니다. V1은 잘못 연결된 교차 사용자 그룹 관계를 `NULL`로 정리하고 DB 복합 외래키로 재발을 차단합니다.

## GitHub Actions Secrets

- `APP_DOMAIN`
- `MYSQL_IMAGE`
- `DB_ROOT_PASSWORD`, `DB_USERNAME`, `DB_PASSWORD`
- `REDIS_PASSWORD`
- `JWT_SECRET`, `GITHUB_TOKEN`
- `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN`
- `SERVER_IP`, `SERVER_USER`, `SERVER_SSH_KEY`

`CI` 워크플로는 백엔드 테스트·JAR, 프런트엔드 lint·test·production build, 운영 의존성 audit를 검증합니다. 수동 `CI/CD Pipeline`은 검증된 불변 이미지만 배포하며, Compose 또는 헬스체크 실패 시 이전 `.env`의 이미지로 복구한 뒤 컨테이너 readiness와 Caddy HTTPS를 다시 확인합니다.

이전에 노출된 DB/JWT 자격증명이 있다면 일반 배포 전에 GitHub의 `JWT_SECRET`을 현재 운영 값과 다른 새 값으로 변경한 뒤 `Rotate Production JWT and Database Credentials` 워크플로로 폐기해야 합니다. 워크플로는 두 값이 같으면 중단하며, JWT 교체 시 기존 로그인 토큰은 모두 무효화됩니다.

## 운영 점검

```bash
docker compose ps
docker compose logs --tail 100 backend frontend caddy
docker exec grass_watch_backend curl --fail http://localhost:8080/actuator/health/readiness
```

MySQL 및 `redis-data`는 정기적으로 별도 저장소에 백업해야 합니다. 배포 자동 롤백은 애플리케이션 이미지와 환경 파일만 되돌리며, 이미 적용된 DB migration을 역으로 실행하지 않습니다.
