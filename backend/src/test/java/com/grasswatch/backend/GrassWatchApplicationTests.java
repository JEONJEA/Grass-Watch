package com.grasswatch.backend;

import com.grasswatch.backend.domain.Inquiry;
import com.grasswatch.backend.domain.InquiryMessage;
import com.grasswatch.backend.domain.InquiryMessageRole;
import com.grasswatch.backend.domain.InquiryStatus;
import com.grasswatch.backend.domain.LoginType;
import com.grasswatch.backend.domain.User;
import com.grasswatch.backend.repository.InquiryRepository;
import com.grasswatch.backend.repository.InquiryMessageRepository;
import com.grasswatch.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import com.grasswatch.backend.security.TokenProvider;

import java.util.Base64;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:grasswatch;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false",
        "spring.flyway.enabled=false",
        "spring.data.redis.repositories.enabled=false",
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
@AutoConfigureMockMvc
class GrassWatchApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenProvider tokenProvider;

    @Autowired
    private InquiryRepository inquiryRepository;

    @Autowired
    private InquiryMessageRepository inquiryMessageRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void clearInquiryFixtures() {
        inquiryMessageRepository.deleteAll();
        inquiryRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void contextLoads() {
    }

    @Test
    void keepAliveIsAccessibleWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/keep-alive"))
                .andExpect(status().isOk())
                .andExpect(content().string("OK"));
    }

    @Test
    void tokenIssuedBeforeJwtSecretRotationIsRejected() throws Exception {
        byte[] oldSecretBytes = new byte[32];
        java.util.Arrays.fill(oldSecretBytes, (byte) 1);
        TokenProvider oldTokenProvider = new TokenProvider(
                Base64.getEncoder().encodeToString(oldSecretBytes), 60);
        oldTokenProvider.afterPropertiesSet();

        String oldToken = oldTokenProvider.createToken(42L, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get("/api/targets")
                        .header("Authorization", "Bearer " + oldToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void regularUserCannotAccessAdminInquiryApi() throws Exception {
        String token = tokenProvider.createToken(42L, List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get("/api/admin/inquiries")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessAdminInquiryApi() throws Exception {
        User admin = userRepository.save(User.builder()
                .email("admin-access@example.com")
                .loginType(LoginType.LOCAL)
                .providerUserId("admin-access@example.com")
                .password("encoded-password")
                .authorities(Set.of("ROLE_ADMIN", "ROLE_USER"))
                .build());
        String token = tokenProvider.createToken(admin.getId(), List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get("/api/admin/inquiries")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void adminAccessFollowsCurrentDatabaseRole() throws Exception {
        User user = userRepository.save(User.builder()
                .email("role-change@example.com")
                .loginType(LoginType.LOCAL)
                .providerUserId("role-change@example.com")
                .password("encoded-password")
                .authorities(Set.of("ROLE_USER"))
                .build());
        String token = tokenProvider.createToken(user.getId(), List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get("/api/admin/inquiries")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        user.setAuthorities(Set.of("ROLE_ADMIN", "ROLE_USER"));
        userRepository.saveAndFlush(user);

        mockMvc.perform(get("/api/admin/inquiries")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        user.setAuthorities(Set.of("ROLE_USER"));
        userRepository.saveAndFlush(user);

        mockMvc.perform(get("/api/admin/inquiries")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminAnswerIsReturnedToInquiryOwner() throws Exception {
        User owner = userRepository.save(User.builder()
                .email("owner@example.com")
                .loginType(LoginType.LOCAL)
                .providerUserId("owner@example.com")
                .password("encoded-password")
                .authorities(Set.of("ROLE_USER"))
                .build());
        User admin = userRepository.save(User.builder()
                .email("admin@example.com")
                .loginType(LoginType.LOCAL)
                .providerUserId("admin@example.com")
                .password("encoded-password")
                .authorities(Set.of("ROLE_ADMIN", "ROLE_USER"))
                .build());
        Inquiry inquiry = inquiryRepository.save(Inquiry.builder()
                .user(owner)
                .title("로그인 문의")
                .content("로그인 후 문의 내역을 확인하고 싶습니다.")
                .status(InquiryStatus.RECEIVED)
                .build());
        inquiryMessageRepository.save(InquiryMessage.builder()
                .inquiry(inquiry)
                .sender(owner)
                .senderRole(InquiryMessageRole.USER)
                .content(inquiry.getContent())
                .build());

        String adminToken = tokenProvider.createToken(
                admin.getId(),
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        mockMvc.perform(patch("/api/admin/inquiries/{id}/answer", inquiry.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"확인 후 답변드립니다.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminAnswer", is("확인 후 답변드립니다.")))
                .andExpect(jsonPath("$.status", is("ANSWERED")));

        String ownerToken = tokenProvider.createToken(
                owner.getId(),
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        mockMvc.perform(get("/api/inquiries")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id", is(inquiry.getId().intValue())))
                .andExpect(jsonPath("$[0].adminAnswer", is("확인 후 답변드립니다.")))
                .andExpect(jsonPath("$[0].status", is("ANSWERED")))
                .andExpect(jsonPath("$[0].answeredByEmail").doesNotExist());

        mockMvc.perform(get("/api/inquiries/{id}/messages", inquiry.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ANSWERED")))
                .andExpect(jsonPath("$.messages[1].senderRole", is("ADMIN")))
                .andExpect(jsonPath("$.messages[1].content", is("확인 후 답변드립니다.")));

        mockMvc.perform(post("/api/inquiries/{id}/messages", inquiry.getId())
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"추가로 확인 부탁드립니다.\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderRole", is("USER")))
                .andExpect(jsonPath("$.content", is("추가로 확인 부탁드립니다.")));

        mockMvc.perform(get("/api/admin/inquiries/{id}/messages", inquiry.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("RECEIVED")))
                .andExpect(jsonPath("$.messages[2].senderRole", is("USER")))
                .andExpect(jsonPath("$.messages[2].content", is("추가로 확인 부탁드립니다.")));
    }

    @Test
    void inquiryMessagesSupportStatusAndIncrementalHistory() throws Exception {
        User owner = userRepository.save(User.builder()
                .email("history-owner@example.com")
                .loginType(LoginType.LOCAL)
                .providerUserId("history-owner@example.com")
                .password("encoded-password")
                .authorities(Set.of("ROLE_USER"))
                .build());
        Inquiry inquiry = inquiryRepository.save(Inquiry.builder()
                .user(owner)
                .title("대화 기록 조회")
                .content("오래된 문의 내용")
                .status(InquiryStatus.ANSWERED)
                .build());
        inquiryMessageRepository.save(InquiryMessage.builder()
                .inquiry(inquiry)
                .sender(owner)
                .senderRole(InquiryMessageRole.USER)
                .content("오래된 문의 내용")
                .build());
        InquiryMessage adminMessage = inquiryMessageRepository.save(InquiryMessage.builder()
                .inquiry(inquiry)
                .sender(owner)
                .senderRole(InquiryMessageRole.ADMIN)
                .content("최근 관리자 답변")
                .build());
        inquiryMessageRepository.saveAndFlush(InquiryMessage.builder()
                .inquiry(inquiry)
                .sender(owner)
                .senderRole(InquiryMessageRole.USER)
                .content("추가 문의 내용")
                .build());

        String ownerToken = tokenProvider.createToken(
                owner.getId(),
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get("/api/inquiries/{id}/messages", inquiry.getId())
                        .param("limit", "2")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("ANSWERED")))
                .andExpect(jsonPath("$.messages[0].content", is("최근 관리자 답변")))
                .andExpect(jsonPath("$.messages[1].content", is("추가 문의 내용")))
                .andExpect(jsonPath("$.hasOlderMessages", is(true)));

        mockMvc.perform(get("/api/inquiries/{id}/messages", inquiry.getId())
                        .param("beforeId", String.valueOf(adminMessage.getId()))
                        .param("limit", "2")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages[0].content", is("오래된 문의 내용")))
                .andExpect(jsonPath("$.hasOlderMessages", is(false)));
    }

    @Test
    void userCannotReadAnotherUsersInquiry() throws Exception {
        User owner = userRepository.save(User.builder()
                .email("owner-isolation@example.com")
                .loginType(LoginType.LOCAL)
                .providerUserId("owner-isolation@example.com")
                .password("encoded-password")
                .authorities(Set.of("ROLE_USER"))
                .build());
        User otherUser = userRepository.save(User.builder()
                .email("other-user@example.com")
                .loginType(LoginType.LOCAL)
                .providerUserId("other-user@example.com")
                .password("encoded-password")
                .authorities(Set.of("ROLE_USER"))
                .build());
        Inquiry inquiry = inquiryRepository.save(Inquiry.builder()
                .user(owner)
                .title("소유권 확인")
                .content("다른 사용자가 볼 수 없어야 합니다.")
                .status(InquiryStatus.RECEIVED)
                .build());
        String otherUserToken = tokenProvider.createToken(
                otherUser.getId(),
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(get("/api/inquiries/{id}", inquiry.getId())
                        .header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/inquiries/{id}/messages", inquiry.getId())
                        .header("Authorization", "Bearer " + otherUserToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/inquiries/{id}/messages", inquiry.getId())
                        .header("Authorization", "Bearer " + otherUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"접근 시도\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void resolvedInquiryDoesNotAcceptUserMessages() throws Exception {
        User owner = userRepository.save(User.builder()
                .email("resolved-owner@example.com")
                .loginType(LoginType.LOCAL)
                .providerUserId("resolved-owner@example.com")
                .password("encoded-password")
                .authorities(Set.of("ROLE_USER"))
                .build());
        Inquiry inquiry = inquiryRepository.save(Inquiry.builder()
                .user(owner)
                .title("해결된 문의")
                .content("추가 메시지를 막아야 합니다.")
                .status(InquiryStatus.RESOLVED)
                .build());
        String ownerToken = tokenProvider.createToken(
                owner.getId(),
                List.of(new SimpleGrantedAuthority("ROLE_USER")));

        mockMvc.perform(post("/api/inquiries/{id}/messages", inquiry.getId())
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"추가 메시지\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCannotSetAnsweredWithoutMessage() throws Exception {
        User admin = userRepository.save(User.builder()
                .email("status-admin@example.com")
                .loginType(LoginType.LOCAL)
                .providerUserId("status-admin@example.com")
                .password("encoded-password")
                .authorities(Set.of("ROLE_ADMIN", "ROLE_USER"))
                .build());
        Inquiry inquiry = inquiryRepository.save(Inquiry.builder()
                .user(admin)
                .title("상태 문의")
                .content("답변 없이 완료 처리할 수 없어야 합니다.")
                .status(InquiryStatus.RECEIVED)
                .build());
        String adminToken = tokenProvider.createToken(
                admin.getId(),
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        mockMvc.perform(patch("/api/admin/inquiries/{id}/status", inquiry.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ANSWERED\"}"))
                .andExpect(status().isBadRequest());
    }
}
