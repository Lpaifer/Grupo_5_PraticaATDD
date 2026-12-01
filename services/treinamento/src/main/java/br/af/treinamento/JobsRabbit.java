package br.af.treinamento;

import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
class JobsRabbit {
    private static final Logger LOG = LoggerFactory.getLogger(JobsRabbit.class);
    private static final String JOBS = "af.training.jobs.v1";
    private static final String RESULTADOS = "af.training.results.v1";
    private static final String FALHAS = "af.training.dead.v1";
    private final JsonMapper json = JsonMapper.builder().build();
    private final RabbitTemplate broker;
    private final JobsJdbc outbox;
    private final Treinamentos treinamentos;

    JobsRabbit(RabbitTemplate broker, JobsJdbc outbox, Treinamentos treinamentos) {
        this.broker = broker;
        this.outbox = outbox;
        this.treinamentos = treinamentos;
    }

    @Bean
    Declarables filas() {
        return new Declarables(QueueBuilder.durable(FALHAS).build(),
                QueueBuilder.durable(JOBS).deadLetterExchange("").deadLetterRoutingKey(FALHAS).build(),
                QueueBuilder.durable(RESULTADOS).deadLetterExchange("").deadLetterRoutingKey(FALHAS).build());
    }

    @Scheduled(fixedDelay = 1500)
    void publicar() {
        for (var item : outbox.pendentes()) {
            var evento = Map.of("eventId", item.eventId(), "jobId", item.jobId(),
                    "tipo", "training.requested.v1", "versaoDataset", item.dataset(),
                    "ocorridoEm", item.criadoEm().toString());
            var mensagem = MessageBuilder.withBody(json.writeValueAsBytes(evento)).setContentType("application/json")
                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT).setMessageId(item.eventId().toString())
                    .setCorrelationId(item.jobId().toString()).build();
            var correlacao = new CorrelationData(item.eventId().toString());
            try {
                broker.send("", JOBS, mensagem, correlacao);
                var confirmacao = correlacao.getFuture().get(3, TimeUnit.SECONDS);
                if (!confirmacao.ack() || correlacao.getReturned() != null) {
                    LOG.warn("RabbitMQ não confirmou o encaminhamento do job {}", item.jobId());
                    break;
                }
                outbox.confirmado(item.eventId());
            } catch (AmqpException | TimeoutException | ExecutionException exception) {
                LOG.warn("Job {} continua na outbox: {}", item.jobId(), exception.getClass().getSimpleName());
                break;
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    @RabbitListener(queues = RESULTADOS)
    void receber(Message mensagem) {
        try {
            treinamentos.aplicar(json.readValue(mensagem.getBody(), Treinamentos.Resultado.class));
        } catch (JacksonException | IllegalArgumentException exception) {
            throw new AmqpRejectAndDontRequeueException("Resultado de treinamento inválido", exception);
        }
    }
}
