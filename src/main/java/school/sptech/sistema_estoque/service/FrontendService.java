
package school.sptech.sistema_estoque.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import school.sptech.sistema_estoque.dto.estoque.movimentacao.MovimentacaoFront;
import school.sptech.sistema_estoque.dto.front.AlertaParaFront;
import school.sptech.sistema_estoque.dto.front.AlertaVerificacaoResponse;
import school.sptech.sistema_estoque.dto.mapper.MovimentacaoMapper;
import school.sptech.sistema_estoque.dto.mq.AlertaVerificacao;
import school.sptech.sistema_estoque.enums.StatusAlertaSolicitacao;
import school.sptech.sistema_estoque.exception.EntidadeNaoExisteException;
import school.sptech.sistema_estoque.model.estoque.*;
import school.sptech.sistema_estoque.port.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class FrontendService {
    private final PedidoEntradaPort entradaPort;
    private final ListaMaterialPort listaPort;
    private final AlertaDevolucaoPort alertaDevolucaoPort;
    private final AlertaSolicitacaoPort alertaSolicitacaoPort;
    private final AlertaVerificacaoPort alertaVerificacaoPort;

    public List<MovimentacaoFront> listarMovimentacoes() {
        List<PedidoEntrada> entradas = entradaPort.findAll();
        List<ListaMaterial> listaMateriais = listaPort.findAll();
        List<MovimentacaoFront> movimentacoes = new ArrayList<>();

        for (PedidoEntrada entrada : entradas) {
            movimentacoes.add(MovimentacaoMapper.fromEntradaEntity(entrada));
        }
        for (ListaMaterial material : listaMateriais) {
            movimentacoes.add(MovimentacaoMapper.fromSolicitacaotoEntity(material));
        }

        movimentacoes.sort((a, b) -> b.dataMovimentacao().compareTo(a.dataMovimentacao()));
        return movimentacoes;
    }

    @Cacheable(value = "alertas")
    public List<AlertaParaFront> listarAlertas() {
        log.info("Buscando do Banco de Dados");
        List<AlertaSolicitacao> alertasSolicitacao = alertaSolicitacaoPort.findAll();
        List<AlertaDevolucao> alertasDevolucao = alertaDevolucaoPort.findAll();

        if (alertasSolicitacao == null) {
            alertasSolicitacao = new ArrayList<>();
        }
        if (alertasDevolucao == null) {
            alertasDevolucao = new ArrayList<>();
        }

        List<AlertaParaFront> alertasParaFront = new ArrayList<>();
        for (AlertaSolicitacao alerta : alertasSolicitacao) {
            if (alerta.getSolicitacao().getAlerta() == null){
                alerta.getSolicitacao().setAlerta(StatusAlertaSolicitacao.TUDO_CERTO.getDescricao());
            }
            if (!alerta.getSolicitacao().getAlerta().contains(StatusAlertaSolicitacao.TUDO_CERTO.getDescricao())){
                if (!alerta.getResolvido()){
                    alertasParaFront.add(fromAlertaSolicitacao(alerta));
                }
            }
        }
        for (AlertaDevolucao alerta : alertasDevolucao) {
            if (!alerta.getDevolvido()){
                alertasParaFront.add(fromAlertaDevolucao(alerta));
            }
        }

        return alertasParaFront;
    }

    public List<AlertaVerificacaoResponse> listarAlertasVerificacao(){
        LocalDateTime inicioDoDia = LocalDate.now().atStartOfDay();
        LocalDateTime fimDoDia = inicioDoDia.plusDays(1);
        return alertaVerificacaoPort.findAllByDataCriacaoBetween(inicioDoDia, fimDoDia).stream()
                .map(this::fromAlertaVerificacao)
                .toList();
    }

    public void resolverAlertaVerificacao(Integer id) {
        AlertaVerificacao alerta = alertaVerificacaoPort.findById(id)
                .orElseThrow(()-> new EntidadeNaoExisteException("Alerta de Verificação Não Encontrado"));
        alerta.setResolvido(true);
        alertaVerificacaoPort.saveAlerta(alerta);
    }

    private AlertaVerificacaoResponse fromAlertaVerificacao(AlertaVerificacao alerta) {
        return new AlertaVerificacaoResponse(
                alerta.getId(),
                alerta.getTipo(),
                alerta.getReferenciaTipo(),
                alerta.getReferenciaId(),
                alerta.getNome(),
                alerta.getDescricao(),
                alerta.getDataCriacao(),
                alerta.getResolvido()
        );
    }

    public AlertaParaFront fromAlertaSolicitacao(AlertaSolicitacao alerta){
        return new AlertaParaFront(
                "Solicitação",
                alerta.getSolicitacao().getProfessor().getNome(),
                alerta.getSolicitacao().getAlerta(),
                alerta.getResolvido(),
                alerta.getId()
        );
    }

    public AlertaParaFront fromAlertaDevolucao(AlertaDevolucao alerta){
        return new AlertaParaFront(
                "Devolução",
                alerta.getSolicitacao().getProfessor().getNome(),
                alerta.getDescricao(),
                alerta.getDevolvido(),
                alerta.getId()
        );
    }

    @CacheEvict(value = "alertas", allEntries = true)
    public void atualizarAlerta(Integer id, String tipoAlerta){
        if (tipoAlerta.equals("Devolução")){
            AlertaDevolucao devolucao = alertaDevolucaoPort.findById(id).orElseThrow(()-> new EntidadeNaoExisteException("Alerta de Devolução Não Encontrado"));
            devolucao.setDevolvido(true);
            alertaDevolucaoPort.saveAlerta(devolucao);
        }else{
            AlertaSolicitacao solicitacao = alertaSolicitacaoPort.findById(id).orElseThrow(()-> new EntidadeNaoExisteException("Alerta de Devolução Não Encontrado"));
            solicitacao.setResolvido(true);
            alertaSolicitacaoPort.saveAlerta(solicitacao);
        }
    }
}
