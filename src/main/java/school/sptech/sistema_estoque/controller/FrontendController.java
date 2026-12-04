package school.sptech.sistema_estoque.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import school.sptech.sistema_estoque.dto.estoque.limite.LimiteRequest;
import school.sptech.sistema_estoque.dto.estoque.limite.LimiteResponse;
import school.sptech.sistema_estoque.dto.estoque.movimentacao.MovimentacaoFront;
import school.sptech.sistema_estoque.dto.front.AlertaParaFront;
import school.sptech.sistema_estoque.dto.front.AlertaVerificacaoResponse;
import school.sptech.sistema_estoque.dto.mapper.LimiteMapper;
import school.sptech.sistema_estoque.service.FrontendService;

import java.util.List;

@RestController
@RequestMapping("v1/frontend")
public class FrontendController {
    private final FrontendService service;

    public FrontendController(FrontendService service) {
        this.service = service;
    }

    @Operation(summary = "Listar Todas as Movimentações")
    @ApiResponses({
            @ApiResponse(responseCode = "204",description = "Nenhuma Movimentação Encontrada"),
            @ApiResponse(responseCode = "200",description = "Movimentações Encontradas")
    })
    @GetMapping("/movimentacoes")
    public ResponseEntity<List<MovimentacaoFront>> listarMovimentacoes() {
        var movimentacoes = service.listarMovimentacoes();
        if (movimentacoes.isEmpty()){return ResponseEntity.noContent().build();}
        return ResponseEntity.ok(movimentacoes);
    }

    @Operation(summary = "Listar Todas os Alertas de Material")
    @ApiResponses({
            @ApiResponse(responseCode = "204",description = "Nenhuma Movimentação Encontrada"),
            @ApiResponse(responseCode = "200",description = "Movimentações Encontradas")
    })
    @GetMapping("/alertas")
    public ResponseEntity<List<AlertaParaFront>> listarAlertas() {
        var alertas = service.listarAlertas();
        if (alertas.isEmpty()){return ResponseEntity.noContent().build();}
        return ResponseEntity.ok(alertas);
    }

    @Operation(summary = "Listar Todas os Alertas de Verificação")
    @ApiResponses({
            @ApiResponse(responseCode = "204",description = "Nenhum Alerta Encontrado"),
            @ApiResponse(responseCode = "200",description = "Alertas Encontrados")
    })
    @GetMapping("/alertas-verificacao")
    public ResponseEntity<List<AlertaVerificacaoResponse>> listarAlertasVerificacao() {
        var alertas = service.listarAlertasVerificacao();
        if (alertas.isEmpty()){return ResponseEntity.noContent().build();}
        return ResponseEntity.ok(alertas);
    }

    @Operation(summary = "Resolver um Alerta de Verificação")
    @ApiResponses({
            @ApiResponse(responseCode = "404",description = "Alerta Não Encontrado"),
            @ApiResponse(responseCode = "200",description = "Alerta Resolvido")
    })
    @PutMapping("/alertas-verificacao/{id}/resolver")
    public ResponseEntity<Void> resolverAlertaVerificacao(@PathVariable Integer id) {
        service.resolverAlertaVerificacao(id);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Atualizar um Alerta")
    @ApiResponses({
            @ApiResponse(responseCode = "400",description = "Corpo para Cadastro Inválido"),
            @ApiResponse(responseCode = "400",description = "Alerta Não Encontrado"),
            @ApiResponse(responseCode = "201",description = "Alerta Atualizado")
    })
    @PutMapping("/alertas/{id}/{tipoAlerta}")
    public ResponseEntity<AlertaParaFront> atualizarAlerta(@PathVariable Integer id, @PathVariable String tipoAlerta) {
        service.atualizarAlerta(id,tipoAlerta);
        return ResponseEntity.ok().build();
    }
}
