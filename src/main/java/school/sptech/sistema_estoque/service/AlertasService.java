package school.sptech.sistema_estoque.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import school.sptech.sistema_estoque.dto.mapper.AlertaVerificacaoMapper;
import school.sptech.sistema_estoque.dto.mq.AlertaMessage;
import school.sptech.sistema_estoque.dto.mq.AlertaVerificacao;
import school.sptech.sistema_estoque.enums.TipoReferencia;
import school.sptech.sistema_estoque.exception.EntidadeInvalidException;
import school.sptech.sistema_estoque.exception.EntidadeNaoExisteException;
import school.sptech.sistema_estoque.port.AlertaDevolucaoPort;
import school.sptech.sistema_estoque.port.AlertaVerificacaoPort;
import school.sptech.sistema_estoque.port.MaterialPort;
import school.sptech.sistema_estoque.port.SolicitacaoPort;

import java.util.Set;

@Slf4j
@Service
@AllArgsConstructor
public class AlertasService {
    private static final Set<String> TIPOS_LEGADOS_MATERIAL =
            Set.of("ESTOQUE_BAIXO", "MATERIAL_VENCIDO", "VENCIMENTO_PROXIMO");

    private final SolicitacaoPort solicitacaoPort;
    private final MaterialPort materialPort;
    private final AlertaDevolucaoPort alertaDevolucaoPort;
    private final AlertaVerificacaoPort alertaVerificacaoPort;

    public void processarAlerta(AlertaMessage mensagem) {
        validarMensagem(mensagem);

        TipoReferencia referenciaTipo = resolverReferenciaTipo(mensagem);
        validarReferencia(referenciaTipo, mensagem.referenciaId());

        if (alertaVerificacaoPort.existsAlertaAberto(
                mensagem.tipo(), referenciaTipo.name(), mensagem.referenciaId())) {
            log.info("Alerta ignorado por já existir uma ocorrência em aberto: tipo={}, referenciaTipo={}, referenciaId={}",
                    mensagem.tipo(), referenciaTipo, mensagem.referenciaId());
            return;
        }

        AlertaVerificacao alerta = AlertaVerificacaoMapper.toEntity(mensagem, referenciaTipo);
        alertaVerificacaoPort.saveAlerta(alerta);
        log.info("Alerta de verificação salvo: tipo={}, referenciaTipo={}, referenciaId={}",
                mensagem.tipo(), referenciaTipo, mensagem.referenciaId());
    }

    private void validarMensagem(AlertaMessage mensagem) {
        if (mensagem == null) {
            throw new EntidadeInvalidException("Mensagem inválida");
        }
        if (mensagem.tipo() == null || mensagem.tipo().isBlank()) {
            throw new EntidadeInvalidException("Mensagem inválida: tipo do alerta ausente");
        }
        if (mensagem.referenciaId() == null) {
            throw new EntidadeInvalidException("Mensagem inválida: referenciaId ausente");
        }
    }

    private TipoReferencia resolverReferenciaTipo(AlertaMessage mensagem) {
        String referenciaTipo = mensagem.referenciaTipo();

        if (referenciaTipo != null && !referenciaTipo.isBlank()) {
            try {
                return TipoReferencia.valueOf(referenciaTipo.trim());
            } catch (IllegalArgumentException e) {
                throw new EntidadeInvalidException("Tipo de referência desconhecido: " + referenciaTipo);
            }
        }

        return inferirReferenciaLegada(mensagem.tipo());
    }

    private TipoReferencia inferirReferenciaLegada(String tipo) {
        if ("SOLICITAÇÃO".equals(tipo)) {
            return TipoReferencia.SOLICITACAO;
        }
        if (TIPOS_LEGADOS_MATERIAL.contains(tipo)) {
            return TipoReferencia.MATERIAL;
        }
        if ("DEVOLUCAO_PENDENTE".equals(tipo)) {
            return TipoReferencia.SOLICITACAO;
        }
        throw new EntidadeInvalidException("Tipo de referência não informado e não inferível para o tipo: " + tipo);
    }

    private void validarReferencia(TipoReferencia referenciaTipo, Integer referenciaId) {
        boolean existe = switch (referenciaTipo) {
            case SOLICITACAO -> solicitacaoPort.findById(referenciaId).isPresent();
            case MATERIAL -> materialPort.findById(referenciaId).isPresent();
            case ALERTA_DEVOLUCAO -> alertaDevolucaoPort.findById(referenciaId).isPresent();
        };

        if (!existe) {
            throw new EntidadeNaoExisteException(
                    "Referência não encontrada: tipo=" + referenciaTipo + ", id=" + referenciaId);
        }
    }
}
