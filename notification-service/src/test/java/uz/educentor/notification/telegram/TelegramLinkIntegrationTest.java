package uz.educentor.notification.telegram;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uz.educentor.common.security.Role;
import uz.educentor.notification.support.NotificationIntegrationTest;
import uz.educentor.notification.telegram.client.TelegramClient;
import uz.educentor.notification.telegram.repository.TelegramLinkRepository;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TelegramLinkIntegrationTest extends NotificationIntegrationTest {

    @MockitoBean
    private TelegramClient telegram;
    @Autowired
    private TelegramLinkRepository links;

    @BeforeEach
    void stubTelegram() {
        when(telegram.sendMessage(anyLong(), anyString())).thenReturn(true);
    }

    @Test
    void linkCode_isForParentsOnly_andValidFor15Minutes() throws Exception {
        UUID parent = fx.user(Role.PARENT);
        mockMvc.perform(post("/api/v1/telegram/link-code").header("Authorization", fx.bearer(parent, Role.PARENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value(org.hamcrest.Matchers.matchesPattern("[A-Z2-9]{8}")))
                .andExpect(jsonPath("$.data.expiresAt").value("2026-10-12T05:15:00Z"))
                .andExpect(jsonPath("$.data.linked").value(false));

        UUID student = fx.user(Role.STUDENT);
        mockMvc.perform(post("/api/v1/telegram/link-code").header("Authorization", fx.bearer(student, Role.STUDENT)))
                .andExpect(status().isForbidden());
    }

    @Test
    void webhook_withWrongOrMissingSecret_isForbidden() throws Exception {
        String body = fx.telegramUpdate(42L, "/start ABCDEFGH");
        mockMvc.perform(post("/api/v1/telegram/webhook").header(SECRET_HEADER, "wrong")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/telegram/webhook").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void startWithValidCode_linksChat_andRepliesInUzbek() throws Exception {
        UUID parent = fx.user(Role.PARENT);
        linkTelegram(parent, Role.PARENT, 1001L);

        assertThat(links.findById(parent)).hasValueSatisfying(link -> {
            assertThat(link.getChatId()).isEqualTo(1001L);
            assertThat(link.getLinkCode()).isNull();
        });
        verify(telegram).sendMessage(eq(1001L), contains("ulandi"));
    }

    @Test
    void expiredOrUnknownCode_isRejected_andChatStaysUnlinked() throws Exception {
        UUID parent = fx.user(Role.PARENT);
        String code = data(mockMvc.perform(post("/api/v1/telegram/link-code")
                .header("Authorization", fx.bearer(parent, Role.PARENT))).andReturn()).get("code").asText();
        clock.set(NOW.plusSeconds(16 * 60));

        mockMvc.perform(post("/api/v1/telegram/webhook").header(SECRET_HEADER, SECRET)
                        .contentType(MediaType.APPLICATION_JSON).content(fx.telegramUpdate(1002L, "/start " + code)))
                .andExpect(status().isOk());

        assertThat(links.findById(parent)).hasValueSatisfying(link -> assertThat(link.getChatId()).isNull());
        verify(telegram).sendMessage(eq(1002L), contains("noto'g'ri"));
    }

    @Test
    void sameChatLinkedByAnotherParent_movesToTheNewParent() throws Exception {
        UUID first = fx.user(Role.PARENT);
        UUID second = fx.user(Role.PARENT);
        linkTelegram(first, Role.PARENT, 1003L);
        linkTelegram(second, Role.PARENT, 1003L);

        assertThat(links.findById(first)).hasValueSatisfying(link -> assertThat(link.getChatId()).isNull());
        assertThat(links.findById(second)).hasValueSatisfying(link -> assertThat(link.getChatId()).isEqualTo(1003L));
    }
}
