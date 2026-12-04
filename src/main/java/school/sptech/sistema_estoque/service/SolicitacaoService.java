package school.sptech.sistema_estoque.service;

import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import school.sptech.sistema_estoque.dto.estoque.front.FrontResponse;
import school.sptech.sistema_estoque.dto.estoque.solicitacao.SolicitacaoFinalizadaResponse;
import school.sptech.sistema_estoque.dto.estoque.solicitacao.SolicitacaoReprovadaResponse;
import school.sptech.sistema_estoque.dto.estoque.solicitacao.SolicitacaoRequest;
import school.sptech.sistema_estoque.dto.mapper.AlertaMapper;
import school.sptech.sistema_estoque.dto.mapper.HistoricoMapper;
import school.sptech.sistema_estoque.dto.mapper.SolicitacaoMapper;
import school.sptech.sistema_estoque.enums.StatusAlertaSolicitacao;
import school.sptech.sistema_estoque.enums.StatusSolicitacao;
import school.sptech.sistema_estoque.exception.EntidadeInvalidException;
import school.sptech.sistema_estoque.exception.EntidadeNaoExisteException;
import school.sptech.sistema_estoque.model.estoque.*;
import school.sptech.sistema_estoque.port.*;
import school.sptech.sistema_estoque.dto.estoque.dashboard.GestaoSolicitacoesDto;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class SolicitacaoService {
    private final ProfessorPort professorPort;
    private final SolicitacaoPort solicitacaoPort;
    private final MotivoPort motivoPort;
    private final MaterialPort materialPort;
    private final ListaMaterialPort listaPort;
    private final AlertaDevolucaoPort devolucaoPort;
    private final HistoricoPort historicoPort;
    private final AlertaSolicitacaoPort alertaSolicitacaoPort;

    @Transactional
    public Solicitacao cadastrarSolicitacao(SolicitacaoRequest request) {
        if (request == null){throw new EntidadeInvalidException("Solicitacao Inválida");}
        Professor professor = professorPort.findById(request.idProfessor()).orElseThrow(()-> new EntidadeNaoExisteException("Professor Não Encontrado"));
        Motivo motivo = motivoPort.findById(request.idMotivo()).orElseThrow(()-> new EntidadeNaoExisteException("Motivo Não Encontrado"));

        List<String> listaMateriais = Arrays.asList(request.materiais().split(","));
        List<String> listaQuantidades = Arrays.asList(request.quantidade().split(","));
        List<String> listaDevolucoes = Arrays.asList(request.deveDevolver().split(","));

        if (listaMateriais.size() != listaQuantidades.size()
                || listaMateriais.size() != listaDevolucoes.size()) {
            throw new EntidadeInvalidException("Materiais, quantidades e devoluções devem possuir o mesmo tamanho");
        }

        Solicitacao solicitacao = SolicitacaoMapper.toEntity(request, professor,motivo, request.dataSolicitacao(), StatusSolicitacao.RECEBIDA);
        Solicitacao paraSalvarHistorico = solicitacaoPort.save(solicitacao);

        List<String> materiaisFaltando = new ArrayList<>();
        List<Integer> quantidadesFaltando = new ArrayList<>();
        Boolean existeFaltando = false;
        for (int i = 0; i < listaMateriais.size(); i++) {
            Material material = materialPort.findByNomeMaterial(listaMateriais.get(i).trim()).orElseThrow(()-> new EntidadeNaoExisteException("Material Não Encontrado"));
            Integer quantidade;
            try {
                quantidade = Integer.valueOf(listaQuantidades.get(i).trim());
            } catch (NumberFormatException e) {
                throw new EntidadeInvalidException("Quantidade inválida para o material " + material.getNomeMaterial());
            }
            if (quantidade == null || quantidade <= 0) {
                throw new EntidadeInvalidException("A quantidade deve ser maior que zero para o material " + material.getNomeMaterial());
            }
            if (material.getQuantidade() == null || material.getQuantidade() < quantidade) {
                throw new EntidadeInvalidException("Estoque insuficiente para o material " + material.getNomeMaterial());
            }

            ListaMaterial listaMaterial = getNovaListaMaterial(paraSalvarHistorico, quantidade, Boolean.valueOf(listaDevolucoes.get(i).trim()), material);
            solicitacaoPort.salvarLista(listaMaterial);
            material.setQuantidade(material.getQuantidade() - quantidade);
            materialPort.save(material);
            if (material.getQuantidade() < listaMaterial.getQuantidade()) {
                Integer faltantes = listaMaterial.getQuantidade() - material.getQuantidade();
                solicitacao.setAlerta(String.format(
                        "%s: %s %d faltando",
                        StatusAlertaSolicitacao.MATERIAIS_INSUFICIENTES.getDescricao(),
                        material.getNomeMaterial(),
                        faltantes
                ));
                alertaSolicitacaoPort.saveAlerta(new AlertaSolicitacao(null,solicitacao,solicitacao.getAlerta(),false));
                materiaisFaltando.add(material.getNomeMaterial());
                quantidadesFaltando.add(faltantes);
                existeFaltando = true;
            } else if (material.getQuantidade() == listaMaterial.getQuantidade()) {
                if (!existeFaltando) {
                    solicitacao.setAlerta(String.format(
                            "%s: Após a solicitação, o estoque ficará sem itens",
                            StatusAlertaSolicitacao.ESTOQUE_VAZIO.getDescricao()
                    ));
                }
            }else {
                if (!existeFaltando){
                    solicitacao.setAlerta(String.format(
                            "%s: Material encaminhado para solicitação",
                            StatusAlertaSolicitacao.TUDO_CERTO.getDescricao()
                    ));
                }
            }
            if (materiaisFaltando.size() > 1){
                List<String> itens = new ArrayList<>();
                for (int j = 0; j < materiaisFaltando.size(); j++) {
                    itens.add(quantidadesFaltando.get(j) + " " + materiaisFaltando.get(j));
                }
                String alerta = String.join(", ", itens);
                solicitacao.setAlerta(String.format(
                        "%s: %s faltando",
                        StatusAlertaSolicitacao.MATERIAIS_INSUFICIENTES.getDescricao(),
                        alerta
                ));
            }
        }
        solicitacaoPort.saveHistorico(HistoricoMapper.toEntity(paraSalvarHistorico));
        solicitacaoPort.save(paraSalvarHistorico);
        return paraSalvarHistorico;
    }

    public Page<Solicitacao> listarSolicitacoes(Pageable pageable) {
        return solicitacaoPort.findAll(pageable);
    }

    public Page<Solicitacao> listarAbertas(Pageable pageable) {
        List<Solicitacao> abertas = solicitacaoPort.findAll().stream()
                .filter(s -> estaEmAberto(s.getId()))
                .toList();
        return paginar(abertas, pageable);
    }

    public Page<SolicitacaoFinalizadaResponse> listarFinalizadas(Pageable pageable) {
        List<SolicitacaoFinalizadaResponse> finalizadas = new ArrayList<>();
        for (Solicitacao s : solicitacaoPort.findAll()) {
            Optional<Historico> ultimo = historicoMaisRecente(s.getId());
            if (ultimo.isPresent()
                    && StatusSolicitacao.FINALIZADA.getDescricao().equals(ultimo.get().getStatusSolicitacao())) {
                finalizadas.add(SolicitacaoMapper.toFinalizadaResponse(s, ultimo.get().getDataAlteracao()));
            }
        }
        finalizadas.sort(Comparator.comparing(SolicitacaoFinalizadaResponse::dataFinalizacao).reversed());
        return paginar(finalizadas, pageable);
    }

    private boolean estaEmAberto(Integer solicitacaoId) {
        String status = statusMaisRecente(solicitacaoId);
        return status == null || !STATUS_FORA_DE_ABERTAS.contains(status);
    }

    private <T> Page<T> paginar(List<T> lista, Pageable pageable) {
        int inicio = (int) pageable.getOffset();
        if (inicio >= lista.size()) {
            return new PageImpl<>(List.of(), pageable, lista.size());
        }
        int fim = Math.min(inicio + pageable.getPageSize(), lista.size());
        return new PageImpl<>(lista.subList(inicio, fim), pageable, lista.size());
    }


    public List<SolicitacaoReprovadaResponse> listarSolicitacoesRejeitadas() {
        List<SolicitacaoReprovadaResponse> rejeitadas = new ArrayList<>();
        for (Solicitacao s : solicitacaoPort.findAll()) {
            Optional<Historico> reprovacao = historicoPort.findBySolicitacaoId(s.getId()).stream()
                    .filter(Optional::isPresent)
                    .map(Optional::get)
                    .filter(h -> h.getStatusSolicitacao() != null
                            && h.getStatusSolicitacao().equals(StatusSolicitacao.REJEITADA.getDescricao()))
                    .max(Comparator.comparing(Historico::getDataAlteracao));
            reprovacao.ifPresent(h -> rejeitadas.add(
                    SolicitacaoMapper.toReprovadaResponse(s, h.getDataAlteracao(), h.getMotivoReprovacao())));
        }
        return rejeitadas;
    }

    public List<AlertaDevolucao> listarDevolucoes() {
        return devolucaoPort.findAll();
    }

    public List<AlertaDevolucao> listarDevolucoesPendentes() {
        return devolucaoPort.findAllNaoDevolvidos();
    }

    public List<ListaMaterial> listarMateriaisPorSolicitacao(Integer solicitacaoId) {
        return listaPort.findBySolicitacaoId(solicitacaoId).stream()
                .filter(Optional::isPresent)
                .map(Optional::get)
                .collect(Collectors.toList());
    }

    public void excluirSolicitacao(Integer id){
        Solicitacao solicitacao = solicitacaoPort.findById(id).orElseThrow(()-> new EntidadeNaoExisteException("Solicitação Não Encontrado"));
        solicitacaoPort.delete(solicitacao);
    }


    @Transactional
    public Solicitacao avaliar(Integer id, Boolean novaDecisao, String motivo) {
        Solicitacao solicitacao = solicitacaoPort.findById(id).orElseThrow(() -> new EntidadeInvalidException("Solicitação não encontrada"));
        List<Optional<Historico>> historicos = solicitacaoPort.findBySolicitacaoId(id);
        List<Optional<ListaMaterial>> listaMaterial = solicitacaoPort.findListaBySolicitacaoId(solicitacao.getId());
        if (listaMaterial.isEmpty()){throw new EntidadeInvalidException("Nenhum Material Associado à esta Solicitação!!");}

        String motivoReprovacao = null;
        if (!novaDecisao) {
            if (motivo == null || motivo.isBlank()) {
                throw new EntidadeInvalidException("Informe o motivo da reprovação");
            }
            motivoReprovacao = motivo.trim();
        }

        StatusSolicitacao status = null;
        if (novaDecisao){
            status = StatusSolicitacao.ACEITA;
            if (solicitacao.getAlerta().contains(StatusAlertaSolicitacao.MATERIAIS_INSUFICIENTES.getDescricao())){
                solicitacaoPort.salvarAlertaSolicitacao(getAlertaSolicitacao(solicitacao, solicitacao.getAlerta()));
                status = StatusSolicitacao.PENDENTE_COMPRA;
            }else if (solicitacao.getAlerta().contains(StatusAlertaSolicitacao.ESTOQUE_VAZIO.getDescricao())){
                solicitacaoPort.salvarAlertaSolicitacao(getAlertaSolicitacao(solicitacao, solicitacao.getAlerta()));
            }
        }else {
            status = StatusSolicitacao.REJEITADA;
            restaurarQuantidadeMateriais(listaMaterial);
        }
        if (!historicos.isEmpty()){
            Historico historico = historicos.getFirst().orElseThrow(() -> new EntidadeInvalidException("Histórico não encontrado"));
            solicitacaoPort.saveHistorico(getNovoHistorico(historico.getSolicitacao(), status, motivoReprovacao));
        }else{
            throw new EntidadeInvalidException("Nenhum Histórico Associado à esta Solicitação!!");
        }
        return solicitacao;
    }

    public Historico getNovoHistorico(Solicitacao solicitacao, StatusSolicitacao status){
        return getNovoHistorico(solicitacao, status, null);
    }

    public Historico getNovoHistorico(Solicitacao solicitacao, StatusSolicitacao status, String motivoReprovacao){
        Historico h = new Historico();
        h.setSolicitacao(solicitacao);
        h.setDataAlteracao(LocalDateTime.now());
        h.setStatusSolicitacao(status.getDescricao());
        h.setMotivoReprovacao(motivoReprovacao);
        return h;
    }

    public void atualizarStatus(Integer solicitacaoId, Integer status) {
        Solicitacao solicitacao = solicitacaoPort.findById(solicitacaoId).orElseThrow(() -> new EntidadeInvalidException("Solicitação não encontrada"));
        Status statusBD = solicitacaoPort.findStatusById(status).orElseThrow(() -> new EntidadeInvalidException("Status não encontrado"));
        StatusSolicitacao statusTarget = StatusSolicitacao.valueOf(statusBD.getDescStatus());
        solicitacaoPort.saveHistorico(getNovoHistorico(solicitacao, statusTarget));
    }

    @Transactional
    public void finalizarSolicitacao(Integer solicitacaoId){
        Solicitacao solicitacao = solicitacaoPort.findById(solicitacaoId).orElseThrow(() -> new EntidadeInvalidException("Solicitação não encontrada"));
        List<Optional<Historico>> historicos = solicitacaoPort.findBySolicitacaoId(solicitacaoId);
        if (!historicos.isEmpty()){
            Historico historico = historicos.getFirst().orElseThrow(() -> new EntidadeInvalidException("Histórico não encontrado"));
            solicitacaoPort.saveHistorico(getNovoHistorico(historico.getSolicitacao(), getNextStatusParaFinalizar(solicitacao)));
        }else{
            throw new EntidadeInvalidException("Nenhum Histórico Associado à esta Solicitação!!");
        }
    }

    @Transactional
    public void verificarPrazos(){
        Status statusExpirado = solicitacaoPort.findStatusById(5).orElseThrow(() -> new EntidadeInvalidException("Status não encontrado"));
        List<Solicitacao> solicitacoes = solicitacaoPort.findAll();
        solicitacoes.forEach(solicitacao -> {
            if (solicitacao.getDataParaEnvio().isBefore(LocalDateTime.now())) {
                solicitacaoPort.saveHistorico(getNovoHistorico(solicitacao,StatusSolicitacao.valueOf(statusExpirado.getDescStatus())));
            }
        });
    }

    public void devolverMaterial(Integer solicitacaoId){
        Solicitacao solicitacao = solicitacaoPort.findById(solicitacaoId).orElseThrow(() -> new EntidadeInvalidException("Solicitação não encontrada"));
        List<Optional<AlertaDevolucao>> alertasOpt = solicitacaoPort.findAlertaBySolicitacaoId(solicitacao.getId());
        if (!alertasOpt.isEmpty()) {
            List<AlertaDevolucao> alertas = alertasOpt.stream().filter(Optional::isPresent).map(Optional::get).toList();
            for (AlertaDevolucao a : alertas){
                if (!a.getDevolvido()){
                    a.setDevolvido(true);
                    solicitacaoPort.salvarAlerta(a);
                    restaurarQuantidadeMateriais(solicitacaoPort.findListaBySolicitacaoId(solicitacao.getId())
                            .stream()
                            .filter(Optional::isPresent)
                            .filter(item -> Boolean.TRUE.equals(item.get().getDeveDevolver()))
                            .toList());
                    solicitacaoPort.saveHistorico(getNovoHistorico(solicitacao,StatusSolicitacao.FINALIZADA));
                }
            }
        }else {
            throw new EntidadeInvalidException("Nenhum Alerta de Devolução Associado à esta Solicitação!!");
        }
    }

    public FrontResponse gerarRelatorio(Integer professorId){
        Professor professor = professorPort.findById(professorId).orElseThrow(() -> new EntidadeInvalidException("Professor não encontrado"));
        Solicitacao solicitacao = solicitacaoPort.findByProfessorId(professor.getId()).orElseThrow(() -> new EntidadeInvalidException("Solicitação não encontrada"));
        List<Optional<ListaMaterial>> listaMaterial = solicitacaoPort.findListaBySolicitacaoId(solicitacao.getId());
        return getNovoFrontResponse(solicitacao, professor, listaMaterial);
    }

    public AlertaSolicitacao getAlertaSolicitacao(Solicitacao solicitacao, String alerta){
        AlertaSolicitacao a = new AlertaSolicitacao();
        a.setSolicitacao(solicitacao);
        a.setResolvido(false);
        a.setDescricao(alerta);
        return a;
    }

    public void restaurarQuantidadeMateriais(List<Optional<ListaMaterial>> listaMaterial){
        for (Optional<ListaMaterial> listaMaterialOpt : listaMaterial) {
            if (listaMaterialOpt.isPresent()) {
                ListaMaterial item = listaMaterialOpt.get();
                Material material = item.getMaterial();
                material.setQuantidade(material.getQuantidade() + item.getQuantidade());
                materialPort.save(material);
            }
        }
    }

    public StatusSolicitacao getNextStatusParaFinalizar(Solicitacao solicitacao){
        List<Optional<ListaMaterial>> listaMaterial = solicitacaoPort.findListaBySolicitacaoId(solicitacao.getId());
        if (listaMaterial.isEmpty()) {
            throw new EntidadeInvalidException("Nenhuma Lista de Materiais Associada à esta Solicitação!!");
        }

        StatusSolicitacao status = StatusSolicitacao.FINALIZADA;
        for (Optional<ListaMaterial> lmOpt : listaMaterial) {
            if (lmOpt.isPresent()) {
                ListaMaterial lm = lmOpt.get();
                if (lm.getDeveDevolver()){
                    status = StatusSolicitacao.PENDENTE_DEVOLUCAO;
                    break;
                }
            }
        }

        if (status == StatusSolicitacao.PENDENTE_DEVOLUCAO){
            solicitacaoPort.salvarAlerta(AlertaMapper.toEntity(solicitacao));
        }
        return status;
    }

    public ListaMaterial getNovaListaMaterial(Solicitacao solicitacao, Integer quantidade,Boolean deveDevolver, Material material){
        ListaMaterial l = new ListaMaterial();
        l.setSolicitacao(solicitacao);
        l.setQuantidade(quantidade);
        l.setReservado(false);
        l.setMaterial(material);
        l.setDeveDevolver(deveDevolver);
        return l;
    }

    public FrontResponse getNovoFrontResponse(Solicitacao solicitacao, Professor professor, List<Optional<ListaMaterial>> listaMateriais){
        List<String> listaMateriaisSave = new ArrayList<>();
        List<String> alertas = new ArrayList<>();
        if (listaMateriais.isEmpty()){
            throw new EntidadeInvalidException("Nenhuma Lista de Materiais Associada à esta Solicitação!!");
        }else {
            for (Optional<ListaMaterial> lmOpt : listaMateriais) {
                lmOpt.ifPresent(lm -> listaMateriaisSave.add(lm.getMaterial().getNomeMaterial()));
            }
        }
        List<Optional<AlertaDevolucao>> alertasOpt = solicitacaoPort.findAlertaBySolicitacaoId(solicitacao.getId());
        alertasOpt.forEach(opt -> opt.ifPresent(alerta -> alertas.add(alerta.getDescricao())));
        return new FrontResponse(solicitacao.getDescricao(),solicitacao.getDataSolicitacao(),solicitacao.getDataParaEnvio(),professor.getNome(),listaMateriaisSave,alertas);
    }

    private static final List<String> STATUS_FINALIZADORES = List.of(
            StatusSolicitacao.REJEITADA.getDescricao(),
            StatusSolicitacao.CANCELADA.getDescricao(),
            StatusSolicitacao.FINALIZADA.getDescricao(),
            StatusSolicitacao.PRAZO_EXPIRADO.getDescricao()
    );

    private static final List<String> STATUS_FORA_DE_ABERTAS = List.of(
            StatusSolicitacao.REJEITADA.getDescricao(),
            StatusSolicitacao.CANCELADA.getDescricao(),
            StatusSolicitacao.FINALIZADA.getDescricao(),
            StatusSolicitacao.PRAZO_EXPIRADO.getDescricao(),
            StatusSolicitacao.PENDENTE_DEVOLUCAO.getDescricao()
    );

    private static final long DIAS_PARA_PROXIMAS = 3;

    public GestaoSolicitacoesDto buscarGestaoSolicitacoes(LocalDateTime dataInicio, LocalDateTime dataFim) {
        LocalDateTime inicio = dataInicio != null ? dataInicio : LocalDateTime.now().minusMonths(1);
        LocalDateTime fim = dataFim != null ? dataFim : LocalDateTime.now();
        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime limiteProximas = agora.plusDays(DIAS_PARA_PROXIMAS);

        long emAberto = 0;
        long proximas = 0;

        for (Solicitacao s : solicitacaoPort.findAll()) {
            boolean dentroDoPeriodo = !s.getDataSolicitacao().isBefore(inicio) && !s.getDataSolicitacao().isAfter(fim);
            if (!dentroDoPeriodo) {
                continue;
            }

            String statusAtual = statusMaisRecente(s.getId());
            if (statusAtual != null && STATUS_FINALIZADORES.contains(statusAtual)) {
                continue;
            }

            emAberto++;

            boolean temPrazoProximo = s.getDataParaEnvio() != null
                    && !s.getDataParaEnvio().isBefore(agora)
                    && !s.getDataParaEnvio().isAfter(limiteProximas);

            if (temPrazoProximo) {
                proximas++;
            }
        }

        return new GestaoSolicitacoesDto(emAberto, proximas);
    }

    private Optional<Historico> historicoMaisRecente(Integer solicitacaoId) {
        Historico maisRecente = null;

        for (Optional<Historico> historicoOpt : historicoPort.findBySolicitacaoId(solicitacaoId)) {
            if (historicoOpt.isEmpty()) {
                continue;
            }

            Historico historico = historicoOpt.get();
            if (maisRecente == null
                    || historico.getDataAlteracao().isAfter(maisRecente.getDataAlteracao())
                    || (historico.getDataAlteracao().isEqual(maisRecente.getDataAlteracao())
                    && historico.getId() > maisRecente.getId())) {
                maisRecente = historico;
            }
        }

        return Optional.ofNullable(maisRecente);
    }

    private String statusMaisRecente(Integer solicitacaoId) {
        return historicoMaisRecente(solicitacaoId)
                .map(Historico::getStatusSolicitacao)
                .orElse(null);
    }
}