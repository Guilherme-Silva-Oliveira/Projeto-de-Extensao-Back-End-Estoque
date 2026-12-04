package school.sptech.sistema_estoque.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import school.sptech.sistema_estoque.dto.mq.AlertaVerificacao;

import java.util.List;

public interface AlertaVerificacaoRepository extends JpaRepository<AlertaVerificacao, Integer> {
    boolean existsByTipoAndReferenciaTipoAndReferenciaIdAndResolvidoFalse(
            String tipo, String referenciaTipo, Integer referenciaId);

    List<AlertaVerificacao> findAllByDataCriacaoBetween(
            java.time.LocalDateTime inicio, java.time.LocalDateTime fim);
}
