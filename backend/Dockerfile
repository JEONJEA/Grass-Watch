# ===== Build Stage =====
FROM gradle:8.5-jdk17 AS build
WORKDIR /app

# Gradle 캐시 활용을 위해 의존성 파일만 먼저 복사
COPY build.gradle settings.gradle* ./
COPY gradle ./gradle
RUN gradle dependencies --no-daemon || true

# 소스 코드 복사 후 빌드
COPY src ./src
RUN gradle bootJar --no-daemon -x test

# ===== Runtime Stage =====
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# 타임존 설정
RUN apk add --no-cache tzdata && \
    cp /usr/share/zoneinfo/Asia/Seoul /etc/localtime && \
    echo "Asia/Seoul" > /etc/timezone

# 빌드된 JAR 복사
COPY --from=build /app/build/libs/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
