package school.sptech.sistema_estoque.dto.mq;

import java.time.LocalDateTime;

public record AlertaMessage(
        String tipo,
        String referenciaTipo,
        Integer referenciaId,
        String nome,
        String descricao,
        LocalDateTime criadoEm
) {}
