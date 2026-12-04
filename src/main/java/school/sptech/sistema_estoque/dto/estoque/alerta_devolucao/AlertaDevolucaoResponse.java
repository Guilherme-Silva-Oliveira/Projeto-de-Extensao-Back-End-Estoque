package school.sptech.sistema_estoque.dto.estoque.alerta_devolucao;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record AlertaDevolucaoResponse(
        @Schema(description = "Identificador do Alerta de Devolução") Integer id,
        @Schema(description = "Solicitacao Associada") Integer solicitacao,
        @Schema(description = "Data de Criação do Alerta") LocalDate dataCriacao
) { }
