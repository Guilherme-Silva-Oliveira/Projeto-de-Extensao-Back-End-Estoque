package school.sptech.sistema_estoque.dto.mq;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter @Setter
public class AlertaVerificacao {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String tipo;
    private String referenciaTipo;
    private Integer referenciaId;
    private String nome;
    private String descricao;
    private LocalDateTime dataCriacao;
    private Boolean resolvido;
}
