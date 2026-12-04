package school.sptech.sistema_estoque.mq;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import school.sptech.sistema_estoque.dto.mq.AlertaMessage;
import school.sptech.sistema_estoque.exception.EntidadeInvalidException;
import school.sptech.sistema_estoque.exception.EntidadeNaoExisteException;
import school.sptech.sistema_estoque.service.AlertasService;

@Slf4j
@Component
@AllArgsConstructor
public class AlertasListener {
    private final AlertasService alertasService;

    @RabbitListener(queues = "${app.rabbitmq.queue-name}", messageConverter = "messageConverter")
    public void receberMensagem(AlertaMessage message) {
        try {
            alertasService.processarAlerta(message);
        } catch (EntidadeNaoExisteException | EntidadeInvalidException e) {
            log.warn("Alerta descartado: {}", e.getMessage());
        }
    }
}
