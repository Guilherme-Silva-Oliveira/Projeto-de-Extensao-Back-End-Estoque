package school.sptech.sistema_estoque.model.estoque;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Getter @Setter
public class Categoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String nomeCategoria;

    @OneToMany(mappedBy = "categoria",cascade = CascadeType.REMOVE,orphanRemoval = true)
    @JsonIgnore
    private List<Material> materiais;
}
