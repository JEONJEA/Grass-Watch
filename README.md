# grass_watch 🌿

타인의 GitHub 및 Solved.ac 활동 상태를 모니터링하고 시각화하는 웹 애플리케이션입니다.

## 주요 기능

- 등록된 사용자의 오늘 GitHub/Solved.ac 활동 조회
- 최근 1년 GitHub 및 Solved.ac 잔디 시각화
- GitHub/Solved.ac ID 유효성 검사
- JWT 기반 인증
- 일반 로그인, GitHub, Google, Kakao를 각각 독립 계정으로 지원
- 모니터링 대상 그룹 관리

## 기술 스택

- Backend: Spring Boot 3.2, Spring Security, Spring Data JPA, MySQL, Redis
- Frontend: Next.js 14, Tailwind CSS, Framer Motion
- Infrastructure: Docker Compose, GitHub Actions

## 로컬 실행

1. 환경 파일을 만듭니다.

```bash
cp .env.example .env
```

2. `.env`의 모든 placeholder를 실제 로컬 전용 값으로 교체합니다. DB 비밀번호는 영문·숫자만 사용하고, JWT 키는 Base64 디코딩 후 32바이트 이상이어야 합니다.

```bash
openssl rand -hex 32       # DB_PASSWORD와 DB_ROOT_PASSWORD를 각각 생성
openssl rand -base64 48    # JWT_SECRET 생성
```

3. 전체 스택을 실행합니다.

```bash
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

백엔드만 로컬에서 실행할 때는 PowerShell에서 아래 스크립트를 사용합니다. 이 스크립트가 루트 `.env`를 읽어 DB·JWT·OAuth 환경변수를 현재 프로세스에 주입합니다.

```powershell
.\backend\run-local.ps1
```

기본 JDBC 주소는 로컬 Compose와 같은 `localhost:3307/grass_watch`입니다. `GITHUB_*`, `GOOGLE_*`, `KAKAO_*` 값이 등록되어야 해당 소셜 로그인이 실제로 동작합니다. 로그인 화면의 세 버튼은 설정 여부와 관계없이 항상 표시됩니다.

로컬 HTTP 환경에서는 `OAUTH2_COOKIE_SECURE=false`를 사용합니다. HTTPS 운영 환경에서는 반드시 `true`로 설정해야 합니다. `FLYWAY_BASELINE_ON_MIGRATE`는 정상적으로 마이그레이션 이력이 관리되는 환경에서는 `false`로 유지하고, 기존 비어 있지 않은 데이터베이스를 Flyway에 최초 편입하는 경우에만 검토 후 일시적으로 활성화합니다.

## 테스트 Compose

테스트 스택도 비밀값을 명시적으로 요구합니다.

```bash
export DB_ROOT_PASSWORD="testrootpassword123"
export DB_USERNAME="grass_watch_test"
export DB_PASSWORD="testapppassword123"
export JWT_SECRET="$(openssl rand -base64 48)"
docker compose -f docker-compose.test.yml up -d --build --wait
```

## 운영 비밀값

운영 배포에는 다음 GitHub Actions Secrets가 필요합니다.

- `DB_ROOT_PASSWORD`: 새 MySQL root 비밀번호
- `DB_USERNAME`: 기존 사용자와 다른 새 애플리케이션 DB 사용자
- `DB_PASSWORD`: 새 애플리케이션 DB 비밀번호
- `JWT_SECRET`: 새 Base64 JWT 서명 키
- `DOCKERHUB_USERNAME`, `DOCKERHUB_TOKEN`
- `SERVER_IP`, `SERVER_USER`, `SERVER_SSH_KEY`

값은 워크플로 로그나 저장소 파일에 직접 기록하지 않습니다. 서버의 `.env`는 권한 `600`으로 생성됩니다.

## 최초 운영 로테이션

공개된 이전 JWT 키와 DB 자격증명은 폐기 대상입니다.

1. 위 Secrets를 모두 새 값으로 설정합니다.
2. `DB_USERNAME`은 기존 운영 사용자와 다른 이름으로 설정합니다.
3. `Rotate Production JWT and Database Credentials` 워크플로를 실행합니다.
4. 확인 입력에 정확히 `ROTATE`를 입력합니다.
5. 성공 로그와 서비스 상태를 확인합니다.

로테이션은 다음 순서로 진행됩니다.

1. 새 DB 사용자를 생성하고 `grass_watch` DB에만 권한을 부여합니다.
2. 새 사용자로 실제 DB 연결을 확인합니다.
3. 새 DB/JWT 값으로 백엔드를 재기동합니다.
4. 백엔드 준비 상태를 확인한 뒤 기존 DB 사용자를 삭제하고 root 비밀번호를 교체합니다.
5. 전체 Compose 상태를 다시 검증합니다.

JWT 키는 즉시 교체되므로 기존 로그인 토큰은 전부 무효화되고 사용자는 다시 로그인해야 합니다.

## 일반 배포

최초 로테이션이 끝난 뒤에는 `CI/CD Pipeline` 워크플로를 사용합니다. 배포는 Grass Watch Compose 리소스만 갱신하며 서버의 다른 Docker 컨테이너를 삭제하지 않습니다. 이미지에는 `latest`와 Git commit SHA 태그가 함께 생성되고 실제 배포에는 SHA 태그가 사용됩니다.
