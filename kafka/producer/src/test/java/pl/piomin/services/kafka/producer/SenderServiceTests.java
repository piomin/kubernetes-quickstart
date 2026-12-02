package pl.piomin.services.kafka.producer;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;
import pl.piomin.services.kafka.common.Info;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class SenderServiceTests {

    @SuppressWarnings("unchecked")
    KafkaTemplate<Long, Info> template = Mockito.mock(KafkaTemplate.class);
    SenderService service;

    @BeforeEach
    void setUp() {
        service = new SenderService(template);
        ReflectionTestUtils.setField(service, "topic", "test-topic");
    }

    @Test
    void sendIncrementsIdAndUsesTopic() {
        when(template.send(eq("test-topic"), any(Long.class), any(Info.class)))
                .thenReturn(new CompletableFuture<>());
        service.send();
        service.send();
        verify(template).send(eq("test-topic"), eq(1L), any(Info.class));
        verify(template).send(eq("test-topic"), eq(2L), any(Info.class));
    }

    @Test
    void sendFailureIsLoggedWithoutNpe(CapturedOutput output) {
        when(template.send(eq("test-topic"), any(Long.class), any(Info.class)))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));
        assertDoesNotThrow(service::send);
        assertThat(output).contains("Failed to send(1)").contains("broker down");
    }

    @Test
    void sendSuccessIsLogged(CapturedOutput output) {
        Info info = new Info(1L, "pod", "ns", "c1", "HELLO");
        var result = new SendResult<>(new ProducerRecord<>("test-topic", 1L, info), null);
        when(template.send(eq("test-topic"), any(Long.class), any(Info.class)))
                .thenReturn(CompletableFuture.completedFuture(result));
        assertDoesNotThrow(service::send);
        assertThat(output).contains("Sent(1)");
    }
}
