package br.com.stockflow.domain.repository;

import br.com.stockflow.domain.entities.Fornecedor;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FornecedorRepository extends JpaRepository<Fornecedor, Long> {

    boolean existsByCnpjIgnoreCaseAndEmpresa_Id(String cnpj, Long empresaId);

    boolean existsByCnpjIgnoreCaseAndEmpresa_IdAndIdNot(String cnpj, Long empresaId, Long id);

    List<Fornecedor> findAllByEmpresa_IdOrderByNomeAsc(Long empresaId);

    Optional<Fornecedor> findByIdAndEmpresa_Id(Long id, Long empresaId);

    List<Fornecedor> findAllByEmpresaIsNull();
}
