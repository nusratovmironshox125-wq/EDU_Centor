package uz.educentor.notification.telegram.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.notification.config.NotificationProperties;
import uz.educentor.notification.telegram.client.TelegramClient;
import uz.educentor.notification.telegram.dto.LinkCodeResponse;
import uz.educentor.notification.telegram.dto.TelegramUpdate;
import uz.educentor.notification.telegram.entity.TelegramLink;
import uz.educentor.notification.telegram.repository.TelegramLinkRepository;
import uz.educentor.notification.telegram.service.TelegramLinkService;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramLinkServiceImpl implements TelegramLinkService {

    private static final String START = "/start";
    /** No 0/O and 1/I, so a code read aloud or typed by hand is not mistaken. */
    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int CODE_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    static final String LINKED = "EDU_Centor: bildirishnomalar shu chatga ulandi.";
    static final String BAD_CODE = "EDU_Centor: kod noto'g'ri yoki muddati o'tgan. Ilovadan yangi kod oling.";
    static final String HELP = "EDU_Centor: ilovadagi \"Telegram'ni ulash\" tugmasidan olingan kodni yuboring: /start KOD";

    private final TelegramLinkRepository repository;
    private final TelegramClient client;
    private final CurrentUserProvider currentUser;
    private final NotificationProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    public LinkCodeResponse newCode() {
        UUID userId = currentUser.current().id();
        TelegramLink link = repository.findById(userId).orElseGet(() -> new TelegramLink(userId));
        String code = randomCode();
        link.setLinkCode(code);
        link.setCodeExpiresAt(Instant.now(clock).plus(properties.linkCodeTtl()));
        repository.save(link);
        String bot = properties.telegram().botUsername();
        String deepLink = bot == null || bot.isBlank() ? null : "https://t.me/" + bot + "?start=" + code;
        return new LinkCodeResponse(code, link.getCodeExpiresAt(), deepLink, link.getChatId() != null);
    }

    @Override
    @Transactional
    public void handleUpdate(TelegramUpdate update) {
        if (update == null || update.message() == null || update.message().chat() == null
                || update.message().chat().id() == null || update.message().text() == null) {
            return;
        }
        long chatId = update.message().chat().id();
        String text = update.message().text().trim();
        if (!text.startsWith(START)) {
            reply(chatId, HELP);
            return;
        }
        String code = text.substring(START.length()).trim().toUpperCase(Locale.ROOT);
        Optional<TelegramLink> found = code.isEmpty() ? Optional.empty() : repository.findByLinkCode(code)
                .filter(link -> link.getCodeExpiresAt() != null
                        && link.getCodeExpiresAt().isAfter(Instant.now(clock)));
        if (found.isEmpty()) {
            reply(chatId, BAD_CODE);
            return;
        }
        // One chat belongs to one user: a chat linked before moves to the new user.
        repository.findByChatId(chatId).filter(other -> !other.getUserId().equals(found.get().getUserId()))
                .ifPresent(other -> {
                    other.setChatId(null);
                    other.setLinkedAt(null);
                    repository.saveAndFlush(other);
                });
        TelegramLink link = found.get();
        link.setChatId(chatId);
        link.setLinkedAt(Instant.now(clock));
        link.setLinkCode(null);
        link.setCodeExpiresAt(null);
        reply(chatId, LINKED);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> chatIdOf(UUID userId) {
        return repository.findById(userId).map(TelegramLink::getChatId);
    }

    private void reply(long chatId, String text) {
        try {
            client.sendMessage(chatId, text);
        } catch (RuntimeException ex) {
            log.warn("Telegram reply to chat {} failed: {}", chatId, ex.getMessage());
        }
    }

    private static String randomCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return code.toString();
    }
}
