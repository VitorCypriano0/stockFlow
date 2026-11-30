package br.com.stockflow.domain.repository;

import br.com.stockflow.domain.entities.Item;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    boolean existsByCodigoIgnoreCaseAndEmpresa_Id(String codigo, Long empresaId);

    boolean existsByCodigoIgnoreCaseAndEmpresa_IdAndIdNot(String codigo, Long empresaId, Long id);

    List<Item> findAllByEmpresa_IdOrderByNomeAsc(Long empresaId);

    Optional<Item> findByIdAndEmpresa_Id(Long id, Long empresaId);

    List<Item> findAllByEmpresaIsNull();
}
