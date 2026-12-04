package school.sptech.sistema_estoque.dto.mapper;

import school.sptech.sistema_estoque.dto.estoque.alerta_devolucao.AlertaDevolucaoResponse;
import school.sptech.sistema_estoque.model.estoque.AlertaDevolucao;

public class AlertaDevolucaoMapper {

    public static AlertaDevolucaoResponse toResponse(AlertaDevolucao entity) {
        return new AlertaDevolucaoResponse(
                entity.getId(),
                entity.getSolicitacao().getId(),
                entity.getDataCriacao()
        );
    }
}
