import http from 'k6/http';
import { check, sleep } from 'k6';

// 테스트 옵션 설정
export let options = {
    vus: 50,         // 50명의 가상 사용자(Virtual Users)가 동시에 접속
    duration: '30s', // 30초 동안 지속적으로 요청 전송
};

export default function () {
    // 💡 변경 필요: 실제 실행 중인 백엔드 URL과 엔드포인트
    const url = 'http://localhost:8080/api/targets';

    // 💡 변경 필요: 백엔드 API가 JWT 로그인을 요구할 경우, 
    // 브라우저 개발자 도구나 Postman에서 발급받은 유효한 토큰(Bearer)을 여기에 넣어야 합니다.
    const params = {
        headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer eyJhbGciOiJIUzUxMiJ9.eyJzdWIiOiJsb2FkdGVzdEB0ZXN0LmNvbSIsImF1dGgiOiJST0xFX1VTRVIiLCJleHAiOjE3NzY2NzE0NjN9.osr4m1ASkoOfKL-jxhsgR3lzXSiNANqek8gRLxYADUNCpiOn5e0TnxRTMUrZPwJoeAt_9ihHM9RNa1Rl0f0gXQ'
        },
    };

    // GET 요청
    let res = http.get(url, params);

    // 응답 검증 (200 OK가 떨어져야 정상 처리된 것으로 간주)
    check(res, {
        'is status 200': (r) => r.status === 200,
    });

    // 사용자 요청 간의 딜레이 (0.1초)
    sleep(0.1);
}
