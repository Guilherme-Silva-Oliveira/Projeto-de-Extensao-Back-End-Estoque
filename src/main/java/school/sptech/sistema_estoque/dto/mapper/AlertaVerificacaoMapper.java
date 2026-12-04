package school.sptech.sistema_estoque.dto.mapper;

import school.sptech.sistema_estoque.dto.mq.AlertaMessage;
import school.sptech.sistema_estoque.dto.mq.AlertaVerificacao;
import school.sptech.sistema_estoque.enums.TipoReferencia;

public class AlertaVerificacaoMapper {

    public static AlertaVerificacao toEntity(AlertaMessage alertaMessage, TipoReferencia referenciaTipo) {
        AlertaVerificacao a = new AlertaVerificacao();
        a.setTipo(alertaMessage.tipo());
        a.setReferenciaTipo(referenciaTipo.name());
        a.setReferenciaId(alertaMessage.referenciaId());
        a.setNome(alertaMessage.nome());
        a.setDescricao(alertaMessage.descricao());
        a.setDataCriacao(alertaMessage.criadoEm());
        a.setResolvido(false);
        return a;
    }
}
