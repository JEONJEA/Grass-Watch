# grass_watch 🌿

**grass_watch**는 타인의 GitHub 및 Solved.ac 잔디(활동 상태)를 실시간으로 모니터링하여 시각적으로 보여주는 웹 애플리케이션입니다.

## 🚀 주요 기능
- **실시간 잔디 모니터링**: 등록된 유저들의 오늘 활동 여부를 대시보드에서 한눈에 확인 (Glow 효과).
- **상세 페이지 시각화**: 
  - `react-github-calendar`를 이용한 최근 1년 GitHub 기여도 확인.
  - Solved.ac 스트릭 및 티어 정보 시각화.
- **ID 유효성 검증**: 존재하지 않는 GitHub/Solved.ac ID 등록 방지.
- **JWT 보안**: Spring Security와 JWT를 이용한 안전한 회원 정보 관리.

## 🛠 기술 스택
- **Backend**: Spring Boot 3.2, Spring Security, Spring Data JPA, MySQL
- **Frontend**: Next.js 14, Tailwind CSS, Lucide React, Framer Motion
- **Infrastructure**: Docker, Docker Compose

## ⚙️ 실행 방법

### 1. 인프라 설정 (MySQL)
브라우저/터미널에서 `mysql` 포트 충돌이 없는지 확인한 후 실행하세요. (현재 포트는 `3307`로 설정되어 있습니다.)
```bash
docker-compose up -d
```

### 2. 백엔드(Backend) 실행
`backend` 폴더로 이동하여 실행합니다.
```bash
cd backend
./gradlew bootRun
```

### 3. 프론트엔드(Frontend) 실행
`frontend` 폴더로 이동하여 실행합니다.
```bash
cd frontend
npm install
npm run dev
```

## 📂 프로젝트 구조
- `backend/`: Spring Boot 프로젝트 소스 코드
- `frontend/`: Next.js 프로젝트 소스 코드
- `docker-compose.yml`: MySQL DB 설정 파일


## How to Run
- 이 프로젝트를 가장 빨리 실행하는 방법입니다. 아래 내용을 docker-compose.yml로 저장하고 실행하세요.

### 1. docker-compose.yml 작성
```yaml
services:
  db:
    image: mysql:8.0
    container_name: grass_watch_db_test
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: grass_watch
      MYSQL_USER: user
      MYSQL_PASSWORD: password
    ports:
      - "3307:3306"
    volumes:
      - ./mysql-test-data:/var/lib/mysql

  backend:
    image: jeonjea/my-project-back-api:1.0
    ports:
      - "8081:8080"
    depends_on:
      - db
    environment:
      SPRING_DATASOURCE_URL: jdbc:mysql://db:3306/grass_watch
      SPRING_DATASOURCE_USERNAME: user
      SPRING_DATASOURCE_PASSWORD: password

  frontend:
    image: jeonjea/my-project-front-web:1.0
    ports:
      - "3001:3000"
    environment:
      NEXT_PUBLIC_API_URL: http://localhost:8081
```
### 2. bash에서 실행
```bash
docker-compose up -d
```