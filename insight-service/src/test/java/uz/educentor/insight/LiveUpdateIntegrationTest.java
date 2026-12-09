package uz.educentor.insight;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.RestClient;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.transaction.support.TransactionTemplate;
import uz.educentor.common.messaging.DeliveryStatus;
import uz.educentor.common.messaging.EventDeliveryClient;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.EventRoutes;
import uz.educentor.common.messaging.EventsProperties;
import uz.educentor.common.messaging.OutboundEvent;
import uz.educentor.common.messaging.OutboxDelivery;
import uz.educentor.common.messaging.OutboxDeliveryRepository;
import uz.educentor.common.messaging.OutboxProperties;
import uz.educentor.common.messaging.OutboxRelay;
import uz.educentor.common.messaging.InternalEvents;
import uz.educentor.common.messaging.InternalEventsToken;
import uz.educentor.common.messaging.Topics;
import uz.educentor.common.security.Role;
import uz.educentor.common.test.InMemoryStorageTestConfiguration;
import uz.educentor.common.test.PostgresTestcontainersConfiguration;
import uz.educentor.common.test.TestJwt;
import uz.educentor.insight.realtime.LiveUpdate;
import uz.educentor.insight.support.InsightFixtures;
import uz.educentor.insight.support.RedisTestcontainersConfiguration;

import java.lang.reflect.Type;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

/**
 * DoD: attendance marked in academic-service reaches the dashboard within seconds, through the real internal
 * event endpoint over HTTP (as the outbox relay sends it), and the people concerned get a live message over STOMP.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({PostgresTestcontainersConfiguration.class, InMemoryStorageTestConfiguration.class,
        RedisTestcontainersConfiguration.class, LiveUpdateIntegrationTest.FixturesConfig.class})
@TestPropertySource(properties = {
        "educentor.jwt.secret=" + TestJwt.SECRET,
        "educentor.outbox.relay-enabled=false",
        "educentor.insight.risk-enabled=false"
})
class LiveUpdateIntegrationTest {

    @LocalServerPort
    private int port;
    @Autowired
    private InternalEventsToken eventsToken;
    @Autowired
    private EventPublisher publisher;
    @Autowired
    private OutboxDeliveryRepository deliveries;
    @Autowired
    private EventDeliveryClient deliveryClient;
    @Autowired
    private OutboxProperties outboxProperties;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private Clock clock;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private InsightFixturesFactory fixtures;

    private InsightFixtures fx;
    private WebSocketStompClient stompClient;
    private RestClient http;

    @BeforeEach
    void setUp() {
        fx = fixtures.create();
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper);
        stompClient.setMessageConverter(converter);
        http = RestClient.create("http://localhost:" + port);
    }

    @AfterEach
    void tearDown() {
        stompClient.stop();
    }

    @Test
    void attendanceEvent_updatesDashboardAndPushesToTeacherAndStudent() throws Exception {
        UUID teacher = fx.user(Role.TEACHER);
        UUID groupId = fx.group(teacher);
        UUID student = fx.user(Role.STUDENT);
        fx.enroll(groupId, student, LocalDate.now().minusMonths(1));
        String teacherBearer = fx.bearer(teacher, Role.TEACHER);
        assertThat(lessonsOnTeacherDashboard(teacherBearer)).isZero();

        BlockingQueue<LiveUpdate> teacherUpdates = subscribe(teacherBearer);
        BlockingQueue<LiveUpdate> studentUpdates = subscribe(fx.bearer(student, Role.STUDENT));

        EventEnvelope marked = fx.attendance(groupId, student, LocalDate.now(), "PRESENT", java.time.Instant.now());
        http.post().uri(InternalEvents.PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header(InternalEvents.TOPIC_HEADER, Topics.ATTENDANCE)
                .header(InternalEvents.TOKEN_HEADER, eventsToken.value())
                .body(objectMapper.writeValueAsString(marked))
                .retrieve()
                .toBodilessEntity();

        LiveUpdate update = teacherUpdates.poll(15, TimeUnit.SECONDS);
        assertThat(update).isNotNull();
        assertThat(update.kind()).isEqualTo("attendance");
        assertThat(update.studentId()).isEqualTo(student);
        assertThat(studentUpdates.poll(5, TimeUnit.SECONDS)).isNotNull();
        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(lessonsOnTeacherDashboard(teacherBearer)).isEqualTo(1));
    }

    /**
     * The whole chain with real HTTP: outbox row and deliveries, the relay, the OpenFeign client, security and the
     * internal endpoint. The event is stored in this service's own outbox and its insight-service delivery points
     * back at this server; the notification-service delivery points at a closed port and has to wait.
     */
    @Test
    void outboxRelay_deliversThroughOpenFeign_andWaitsForUnreachableReceiver() {
        UUID teacher = fx.user(Role.TEACHER);
        UUID groupId = fx.group(teacher);
        UUID student = fx.user(Role.STUDENT);
        fx.enroll(groupId, student, LocalDate.now().minusMonths(1));
        String teacherBearer = fx.bearer(teacher, Role.TEACHER);
        EventEnvelope marked = fx.attendance(groupId, student, LocalDate.now(), "PRESENT", java.time.Instant.now());

        transactions.executeWithoutResult(status -> publisher.publish(new OutboundEvent(Topics.ATTENDANCE,
                student.toString(), marked.eventType(), marked.version(), marked.aggregateId(), marked.payload())));
        OutboxRelay relay = new OutboxRelay(deliveries, deliveryClient, new EventsProperties("http://localhost:{port}",
                Map.of(EventRoutes.INSIGHT, URI.create("http://localhost:" + port),
                        EventRoutes.NOTIFICATION, URI.create("http://localhost:1")), null),
                eventsToken, outboxProperties, clock);
        // the bean is @Transactional; this hand-made instance gets the same transaction from here
        transactions.executeWithoutResult(status -> relay.relay());

        List<OutboxDelivery> mine = transactions.execute(status -> deliveries.findAll().stream()
                .filter(delivery -> delivery.getEvent().getMessageKey().equals(student.toString()))
                .toList());
        assertThat(mine).hasSize(2);
        assertThat(mine).filteredOn(d -> d.getTargetService().equals(EventRoutes.INSIGHT)).singleElement()
                .satisfies(d -> assertThat(d.getStatus()).isEqualTo(DeliveryStatus.SENT));
        assertThat(mine).filteredOn(d -> d.getTargetService().equals(EventRoutes.NOTIFICATION)).singleElement()
                .satisfies(d -> {
                    assertThat(d.getStatus()).isEqualTo(DeliveryStatus.PENDING);
                    assertThat(d.getAttempts()).isEqualTo(1);
                    assertThat(d.getLastError()).isNotBlank();
                });
        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(lessonsOnTeacherDashboard(teacherBearer)).isEqualTo(1));
    }

    @Test
    void connectWithoutToken_isRefused() {
        assertThatThrownBy(() -> stompClient.connectAsync("ws://localhost:" + port + "/ws",
                new WebSocketHttpHeaders(), new StompHeaders(), new StompSessionHandlerAdapter() {
                }).get(5, TimeUnit.SECONDS).subscribe("/user/queue/updates", new StompFrameHandler() {
                    @Override
                    public Type getPayloadType(StompHeaders headers) {
                        return LiveUpdate.class;
                    }

                    @Override
                    public void handleFrame(StompHeaders headers, Object payload) {
                    }
                }))
                .isInstanceOfAny(ExecutionException.class, java.util.concurrent.TimeoutException.class,
                        IllegalStateException.class);
    }

    private BlockingQueue<LiveUpdate> subscribe(String bearer) throws Exception {
        StompHeaders connect = new StompHeaders();
        connect.add(HttpHeaders.AUTHORIZATION, bearer);
        StompSession session = stompClient.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(),
                connect, new StompSessionHandlerAdapter() {
                }).get(5, TimeUnit.SECONDS);
        BlockingQueue<LiveUpdate> updates = new LinkedBlockingQueue<>();
        StompSession.Receiptable subscription = session.subscribe("/user/queue/updates", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return LiveUpdate.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                updates.add((LiveUpdate) payload);
            }
        });
        assertThat(subscription).isNotNull();
        // let the broker register the subscription before events flow
        Thread.sleep(300);
        return updates;
    }

    private int lessonsOnTeacherDashboard(String bearer) throws Exception {
        String body = http.get().uri("/api/v1/dashboard/teacher").header(HttpHeaders.AUTHORIZATION, bearer)
                .retrieve().body(String.class);
        JsonNode rows = objectMapper.readTree(body).get("data").get("groups").get(0).get("rows");
        return rows.get(0).get("attendancePercent").isNull() ? 0 : 1;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixturesConfig {

        @Bean
        InsightFixturesFactory insightFixturesFactory(ObjectMapper objectMapper,
                                                      uz.educentor.common.security.JwtTokenService tokens,
                                                      uz.educentor.common.messaging.IdempotentConsumer consumer,
                                                      uz.educentor.common.replica.UserReplicaService users,
                                                      uz.educentor.common.groupreplica.GroupReplicaService groups,
                                                      uz.educentor.insight.messaging.InsightEventHandler handler) {
            return () -> new InsightFixtures(objectMapper, tokens, consumer, users, groups, handler);
        }
    }

    interface InsightFixturesFactory {
        InsightFixtures create();
    }
}
