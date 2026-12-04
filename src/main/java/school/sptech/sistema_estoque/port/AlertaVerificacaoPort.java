package school.sptech.sistema_estoque.port;

import school.sptech.sistema_estoque.dto.mq.AlertaVerificacao;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AlertaVerificacaoPort {
    List<AlertaVerificacao> findAll();
    List<AlertaVerificacao> findAllByDataCriacaoBetween(LocalDateTime inicio, LocalDateTime fim);
    Optional<AlertaVerificacao> findById(Integer id);
    boolean existsAlertaAberto(String tipo, String referenciaTipo, Integer referenciaId);
    void saveAlerta(AlertaVerificacao alerta);
}
