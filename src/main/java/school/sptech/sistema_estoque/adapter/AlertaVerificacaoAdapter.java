package school.sptech.sistema_estoque.adapter;

import org.springframework.stereotype.Component;
import school.sptech.sistema_estoque.dto.mq.AlertaVerificacao;
import school.sptech.sistema_estoque.port.AlertaVerificacaoPort;
import school.sptech.sistema_estoque.repository.AlertaVerificacaoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class AlertaVerificacaoAdapter implements AlertaVerificacaoPort {
    private final AlertaVerificacaoRepository repository;

    public AlertaVerificacaoAdapter(AlertaVerificacaoRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<AlertaVerificacao> findAll() {
        return repository.findAll();
    }

    @Override
    public List<AlertaVerificacao> findAllByDataCriacaoBetween(LocalDateTime inicio, LocalDateTime fim) {
        return repository.findAllByDataCriacaoBetween(inicio, fim);
    }

    @Override
    public Optional<AlertaVerificacao> findById(Integer id) {
        return repository.findById(id);
    }

    @Override
    public boolean existsAlertaAberto(String tipo, String referenciaTipo, Integer referenciaId) {
        return repository.existsByTipoAndReferenciaTipoAndReferenciaIdAndResolvidoFalse(
                tipo, referenciaTipo, referenciaId);
    }

    @Override
    public void saveAlerta(AlertaVerificacao alerta) {
        repository.save(alerta);
    }
}
