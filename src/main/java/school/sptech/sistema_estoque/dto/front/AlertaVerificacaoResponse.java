package school.sptech.sistema_estoque.dto.front;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record AlertaVerificacaoResponse(
        @Schema(description = "Identificador do Alerta de Verificação") Integer id,
        @Schema(description = "Tipo do Alerta") String tipo,
        @Schema(description = "Tipo da Entidade Referenciada") String referenciaTipo,
        @Schema(description = "Identificador da Entidade Referenciada") Integer referenciaId,
        @Schema(description = "Nome do Alerta") String nome,
        @Schema(description = "Descrição do Alerta") String descricao,
        @Schema(description = "Data de Criação do Alerta") LocalDateTime dataCriacao,
        @Schema(description = "Indica se o Alerta foi Resolvido") Boolean resolvido
) { }
