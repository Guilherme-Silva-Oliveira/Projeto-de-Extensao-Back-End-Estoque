
package school.sptech.sistema_estoque.service;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import school.sptech.sistema_estoque.dto.estoque.categoria.CategoriaRequest;
import school.sptech.sistema_estoque.exception.EntidadeInvalidException;
import school.sptech.sistema_estoque.exception.EntidadeNaoExisteException;
import school.sptech.sistema_estoque.model.estoque.Categoria;
import school.sptech.sistema_estoque.port.CategoriaPort;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@AllArgsConstructor
public class CategoriaService {
    private final CategoriaPort categoriaPort;

    @CacheEvict(value = "categorias", allEntries = true)
    public Categoria cadastrarCategoria(CategoriaRequest request){
        if (request == null) {throw new EntidadeInvalidException("Categoria Inválida");}
        if (categoriaPort.findByNomeCategoria(request.nomeCategoria()).isPresent()) {throw new ResponseStatusException(HttpStatus.CONFLICT, "Categoria com esse nome já existe");}
        Categoria c = new Categoria(); c.setNomeCategoria(request.nomeCategoria());
        return categoriaPort.save(c);
    }

    @Cacheable(value = "categorias")
    public List<Categoria> listarCategorias(){
        log.info("Buscando no Banco de Dados");
        return categoriaPort.findAll();
    }

    @CacheEvict(value = "categorias", allEntries = true)
    public void excluirCategoria(Integer id){
        Categoria categoria = categoriaPort.findById(id).orElseThrow(()-> new EntidadeNaoExisteException("Categoria Não Encontrada"));
        categoriaPort.delete(categoria);
    }
}
